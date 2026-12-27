package com.xshards.manager;

import com.xshards.XShards;
import com.xshards.model.ShopItem;
import com.xshards.storage.DatabaseManager;
import com.xshards.util.ColorUtil;
import com.xshards.util.ItemSerializer;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Manages shard shop items, custom display names/lore, and database persistence.
 */
public class ShopManager {
    private final XShards plugin;
    private final DatabaseManager db;
    private final Map<Integer, ShopItem> items = new ConcurrentHashMap<>();

    public ShopManager(XShards plugin, DatabaseManager db) {
        this.plugin = plugin;
        this.db = db;
        loadAll();
    }

    public int getShopSize() {
        int size = plugin.getConfig().getInt("store.size", 54);
        return Math.min(54, Math.max(9, (size / 9) * 9));
    }

    public String getShopTitle() {
        return ColorUtil.colorize(plugin.getConfig().getString("store.title", "&6&lShard Shop"));
    }

    public String getConfirmTitle() {
        return ColorUtil.colorize(plugin.getConfig().getString("store.confirm-title", "&a&lConfirm Purchase"));
    }

    public Map<Integer, ShopItem> getItems() {
        return Collections.unmodifiableMap(items);
    }

    public ShopItem getItem(int slot) {
        return items.get(slot);
    }

    public void addItem(int slot, ItemStack item, double price) {
        ShopItem shopItem = new ShopItem(item.clone(), price);
        items.put(slot, shopItem);
        saveItemAsync(slot, shopItem);
    }

    public boolean editPrice(int slot, double newPrice) {
        ShopItem existing = items.get(slot);
        if (existing == null) {
            return false;
        }
        existing.setPrice(newPrice);
        saveItemAsync(slot, existing);
        return true;
    }

    public boolean setDisplayName(int slot, String displayName) {
        ShopItem existing = items.get(slot);
        if (existing == null) {
            return false;
        }
        existing.setCustomDisplayName(displayName);
        saveItemAsync(slot, existing);
        return true;
    }

    public boolean setLore(int slot, List<String> lore) {
        ShopItem existing = items.get(slot);
        if (existing == null) {
            return false;
        }
        existing.setCustomLore(lore);
        saveItemAsync(slot, existing);
        return true;
    }

    public boolean removeItem(int slot) {
        if (items.remove(slot) == null) {
            return false;
        }
        Runnable task = () -> {
            try (Connection conn = db.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM shop_items WHERE slot = ?")) {
                ps.setInt(1, slot);
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to delete shop item in slot " + slot, e);
            }
        };
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
        return true;
    }

    public ItemStack buildDisplayItem(ShopItem shopItem) {
        ItemStack display = shopItem.getItem();
        ItemMeta meta = display.getItemMeta();
        if (meta == null) {
            return display;
        }

        if (shopItem.getCustomDisplayName() != null && !shopItem.getCustomDisplayName().isEmpty()) {
            meta.setDisplayName(ColorUtil.colorize(shopItem.getCustomDisplayName()));
        }

        String formattedPrice = formatPrice(shopItem.getPrice());
        List<String> sourceLore = !shopItem.getCustomLore().isEmpty()
                ? shopItem.getCustomLore()
                : plugin.getConfig().getStringList("store.default-lore");

        List<String> finalLore = new ArrayList<>();
        if (sourceLore != null && !sourceLore.isEmpty()) {
            for (String line : sourceLore) {
                finalLore.add(ColorUtil.colorize(line.replace("{price}", formattedPrice)));
            }
        } else {
            finalLore.add(ColorUtil.colorize("&7Price: &d" + formattedPrice + " &fShards"));
        }
        meta.setLore(finalLore);
        display.setItemMeta(meta);
        return display;
    }

    public static String formatPrice(double price) {
        if (price == Math.floor(price)) {
            return String.valueOf((long) price);
        }
        return String.valueOf(price);
    }

    public void loadAll() {
        items.clear();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT slot, item_data, price, display_name, lore FROM shop_items");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int slot = rs.getInt("slot");
                byte[] data = rs.getBytes("item_data");
                double price = rs.getDouble("price");
                String displayName = rs.getString("display_name");
                String loreStr = rs.getString("lore");

                ItemStack stack = ItemSerializer.deserialize(data);
                if (stack != null) {
                    ShopItem shopItem = new ShopItem(stack, price);
                    if (displayName != null && !displayName.isEmpty()) {
                        shopItem.setCustomDisplayName(displayName);
                    }
                    if (loreStr != null && !loreStr.isEmpty()) {
                        shopItem.setCustomLore(Arrays.asList(loreStr.split("\n")));
                    }
                    items.put(slot, shopItem);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load shop items from database", e);
        }
    }

    private void saveItemAsync(int slot, ShopItem item) {
        byte[] serialized = ItemSerializer.serialize(item.getItem());
        double price = item.getPrice();
        String displayName = item.getCustomDisplayName();
        String loreJoined = item.getCustomLore().isEmpty() ? null : String.join("\n", item.getCustomLore());

        Runnable task = () -> {
            String sql = db.isMySQL()
                    ? "INSERT INTO shop_items (slot, item_data, price, display_name, lore) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE item_data = VALUES(item_data), price = VALUES(price), display_name = VALUES(display_name), lore = VALUES(lore)"
                    : "INSERT OR REPLACE INTO shop_items (slot, item_data, price, display_name, lore) VALUES (?, ?, ?, ?, ?)";
            try (Connection conn = db.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, slot);
                ps.setBytes(2, serialized);
                ps.setDouble(3, price);
                ps.setString(4, displayName);
                ps.setString(5, loreJoined);
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save shop item in slot " + slot, e);
            }
        };

        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
    }
}
