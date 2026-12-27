package com.xshards.manager;

import com.xshards.XShards;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.storage.DatabaseManager;
import com.xshards.util.ColorUtil;
import com.xshards.util.ItemSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Manages the categorized Shard Shop, limited-time category schedules,
 * per-item stock limits, optional auto-restocking, and full SQLite/MySQL persistence.
 */
public class ShopManager {
    private final XShards plugin;
    private final DatabaseManager db;
    private final Map<String, ShopCategory> categories = new LinkedHashMap<>();
    private BukkitTask restockTask;

    public ShopManager(XShards plugin, DatabaseManager db) {
        this.plugin = plugin;
        this.db = db;
        loadAll();
        startRestockTask();
    }

    public int getMainMenuSize() {
        return ShopCategory.normalizeSize(plugin.getConfig().getInt("store.size", 27));
    }

    public void setMainMenuSize(int size) {
        plugin.getConfig().set("store.size", ShopCategory.normalizeSize(size));
        plugin.saveConfig();
    }

    public String getShopTitle() {
        return ColorUtil.colorize(plugin.getConfig().getString("store.title", "&6&lShard Shop"));
    }

    public String getConfirmTitle() {
        return ColorUtil.colorize(plugin.getConfig().getString("store.confirm-title", "&a&lConfirm Purchase"));
    }

    public Collection<ShopCategory> getCategories() {
        return Collections.unmodifiableCollection(categories.values());
    }

    public ShopCategory getCategory(String id) {
        if (id == null) {
            return null;
        }
        return categories.get(id.toLowerCase());
    }

    public ShopCategory getCategoryAtSlot(int slot, boolean includeInactive) {
        for (ShopCategory cat : categories.values()) {
            if (cat.getSlot() == slot && (includeInactive || cat.isActiveNow())) {
                return cat;
            }
        }
        return null;
    }

    public ShopCategory createCategory(String id, String displayName, ItemStack icon) {
        String key = id.toLowerCase().replaceAll("[^a-z0-9_-]", "");
        if (key.isEmpty() || categories.containsKey(key)) {
            return null;
        }
        int freeSlot = findFreeMainSlot();
        ShopCategory cat = new ShopCategory(key, displayName, freeSlot, 27, icon);
        cat.setLore(Arrays.asList("&7Click to browse items!"));
        categories.put(key, cat);
        saveAllAsync();
        return cat;
    }

    public boolean deleteCategory(String id) {
        if (categories.remove(id.toLowerCase()) != null) {
            saveAllAsync();
            return true;
        }
        return false;
    }

    public void restockAll() {
        for (ShopCategory cat : categories.values()) {
            cat.restockAll();
        }
        saveAllAsync();
    }

    public void restockCategory(String categoryId) {
        ShopCategory cat = getCategory(categoryId);
        if (cat != null) {
            cat.restockAll();
            saveAllAsync();
        }
    }

    private int findFreeMainSlot() {
        int max = getMainMenuSize();
        for (int i = 0; i < max; i++) {
            if (getCategoryAtSlot(i, true) == null) {
                return i;
            }
        }
        return 0;
    }

    public ItemStack buildCategoryIcon(ShopCategory cat, boolean editorMode) {
        ItemStack display = cat.getIcon();
        ItemMeta meta = display.getItemMeta();
        if (meta == null) {
            return display;
        }
        meta.setDisplayName(ColorUtil.colorize(cat.getDisplayName()));
        List<String> lore = new ArrayList<>();
        for (String line : cat.getLore()) {
            lore.add(ColorUtil.colorize(line));
        }
        if (cat.isScheduled()) {
            String start = cat.getStartDate() != null ? cat.getStartDate() : "Always";
            String end = cat.getEndDate() != null ? cat.getEndDate() : "Always";
            lore.add(ColorUtil.colorize("&8Event: &e" + start + " &7-> &e" + end));
        }
        if (editorMode) {
            lore.add("");
            lore.add(ColorUtil.colorize("&7ID: &f" + cat.getId() + " &8| &7Slot: &f" + cat.getSlot() + " &8| &7Size: &f" + cat.getSize()));
            lore.add(ColorUtil.colorize("&7Status: " + (cat.isActiveNow() ? "&aACTIVE" : "&cHIDDEN (Scheduled)")));
            lore.add(ColorUtil.colorize("&eLeft-Click: &fEdit Items"));
            lore.add(ColorUtil.colorize("&bRight-Click: &fCategory Settings"));
        }
        meta.setLore(lore);
        display.setItemMeta(meta);
        return display;
    }

    public ItemStack buildDisplayItem(ShopItem shopItem, boolean editorMode) {
        ItemStack original = shopItem.getItem();
        ItemStack display = new ItemStack(original.getType(), original.getAmount());
        ItemMeta meta = display.getItemMeta();
        if (meta == null) {
            return display;
        }
        ItemMeta origMeta = original.getItemMeta();
        if (origMeta != null && origMeta.hasCustomModelData()) {
            meta.setCustomModelData(origMeta.getCustomModelData());
        }

        if (shopItem.getCustomDisplayName() != null && !shopItem.getCustomDisplayName().isEmpty()) {
            meta.setDisplayName(ColorUtil.colorize(shopItem.getCustomDisplayName()));
        } else {
            meta.setDisplayName(ColorUtil.colorize("&f" + formatMaterialName(original.getType().name())));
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

        if (!shopItem.isUnlimited()) {
            if (shopItem.isInStock()) {
                finalLore.add(ColorUtil.colorize("&7Stock: &a" + shopItem.getCurrentStock() + "&7/&f" + shopItem.getMaxStock()));
            } else {
                finalLore.add(ColorUtil.colorize("&c&lOUT OF STOCK"));
            }
            if (shopItem.isAutoRestockEnabled() && shopItem.getRestockIntervalMinutes() > 0) {
                finalLore.add(ColorUtil.colorize("&8Auto-restocks every " + shopItem.getRestockIntervalMinutes() + "m"));
            }
        }

        if (editorMode) {
            finalLore.add("");
            finalLore.add(ColorUtil.colorize("&eClick to edit price, stock, restock & lore"));
        } else {
            finalLore.add(ColorUtil.colorize("&eLeft-Click: &7Buy 1 &8| &bRight-Click: &7Buy Multiple"));
            finalLore.add(ColorUtil.colorize("&8Hold SHIFT to inspect original item"));
        }

        meta.setLore(finalLore);
        display.setItemMeta(meta);
        return display;
    }

    private String formatMaterialName(String raw) {
        String[] parts = raw.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    public static String formatPrice(double price) {
        if (price == Math.floor(price)) {
            return String.valueOf((long) price);
        }
        return String.valueOf(price);
    }

    private void startRestockTask() {
        if (restockTask != null) {
            restockTask.cancel();
        }
        restockTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            boolean changed = false;
            for (ShopCategory cat : categories.values()) {
                for (ShopItem item : cat.getItems().values()) {
                    if (item.needsAutoRestock(now)) {
                        item.restock();
                        changed = true;
                    }
                }
            }
            if (changed) {
                saveAllAsync();
            }
        }, 1200L, 1200L);
    }

    public void shutdown() {
        if (restockTask != null) {
            restockTask.cancel();
        }
        saveAllSync();
    }

    public void loadAll() {
        categories.clear();
        try (Connection conn = db.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, display_name, title, slot, size, icon_data, lore, start_date, end_date FROM shop_categories");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("id");
                    String name = rs.getString("display_name");
                    String title = rs.getString("title");
                    int slot = rs.getInt("slot");
                    int size = rs.getInt("size");
                    ItemStack icon = ItemSerializer.deserialize(rs.getBytes("icon_data"));
                    String loreStr = rs.getString("lore");

                    ShopCategory cat = new ShopCategory(id, name, slot, size, icon);
                    cat.setTitle(title);
                    if (loreStr != null && !loreStr.isEmpty()) {
                        cat.setLore(Arrays.asList(loreStr.split("\n", -1)));
                    }
                    cat.setStartDate(rs.getString("start_date"));
                    cat.setEndDate(rs.getString("end_date"));
                    categories.put(cat.getId(), cat);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT category_id, slot, item_data, price, display_name, lore, max_stock, current_stock, auto_restock, restock_interval_minutes, last_restock FROM shop_category_items");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ShopCategory cat = categories.get(rs.getString("category_id").toLowerCase());
                    if (cat == null) continue;
                    ItemStack stack = ItemSerializer.deserialize(rs.getBytes("item_data"));
                    if (stack == null) continue;

                    ShopItem item = new ShopItem(stack, rs.getDouble("price"));
                    item.setCustomDisplayName(rs.getString("display_name"));
                    String loreStr = rs.getString("lore");
                    if (loreStr != null && !loreStr.isEmpty()) {
                        item.setCustomLore(Arrays.asList(loreStr.split("\n", -1)));
                    }
                    item.setMaxStock(rs.getInt("max_stock"));
                    item.setCurrentStock(rs.getInt("current_stock"));
                    item.setAutoRestockEnabled(rs.getBoolean("auto_restock"));
                    item.setRestockIntervalMinutes(rs.getInt("restock_interval_minutes"));
                    item.setLastRestockTime(rs.getLong("last_restock"));

                    cat.setItem(rs.getInt("slot"), item);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load shop data from database", e);
        }

        if (categories.isEmpty()) {
            createDefaultCategories();
            saveAllSync();
        }
    }

    private void createDefaultCategories() {
        ShopCategory general = new ShopCategory("general", "&6&lGeneral Shop", 11, 27, new ItemStack(Material.DIAMOND));
        general.setLore(Arrays.asList("&7Everyday items & gear.", "&eClick to browse!"));
        ShopItem gapple = new ShopItem(new ItemStack(Material.GOLDEN_APPLE, 1), 25);
        gapple.setCustomDisplayName("&6Golden Apple");
        general.setItem(13, gapple);
        categories.put(general.getId(), general);

        ShopCategory christmas = new ShopCategory("christmas", "&c&lChristmas &f&lSale", 15, 27, new ItemStack(Material.SPRUCE_SAPLING));
        christmas.setLore(Arrays.asList("&7Limited-time holiday items!", "&cOnly available during December!"));
        christmas.setStartDate("2026-12-01");
        christmas.setEndDate("2026-12-31");
        ShopItem star = new ShopItem(new ItemStack(Material.NETHER_STAR, 1), 100);
        star.setCustomDisplayName("&b&lHoliday Star");
        star.setMaxStock(1000);
        star.setAutoRestockEnabled(false);
        star.setRestockIntervalMinutes(1440);
        christmas.setItem(13, star);
        categories.put(christmas.getId(), christmas);
    }

    public void saveAllAsync() {
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, this::saveAllSync);
        } else {
            saveAllSync();
        }
    }

    public synchronized void saveAllSync() {
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (Statement del = conn.createStatement()) {
                    del.executeUpdate("DELETE FROM shop_category_items");
                    del.executeUpdate("DELETE FROM shop_categories");
                }

                try (PreparedStatement psCat = conn.prepareStatement(
                        "INSERT INTO shop_categories (id, display_name, title, slot, size, icon_data, lore, start_date, end_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
                     PreparedStatement psItem = conn.prepareStatement(
                             "INSERT INTO shop_category_items (category_id, slot, item_data, price, display_name, lore, max_stock, current_stock, auto_restock, restock_interval_minutes, last_restock) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {

                    for (ShopCategory cat : new ArrayList<>(categories.values())) {
                        psCat.setString(1, cat.getId());
                        psCat.setString(2, cat.getDisplayName());
                        psCat.setString(3, cat.getTitle());
                        psCat.setInt(4, cat.getSlot());
                        psCat.setInt(5, cat.getSize());
                        psCat.setBytes(6, ItemSerializer.serialize(cat.getIcon()));
                        psCat.setString(7, cat.getLore().isEmpty() ? null : String.join("\n", cat.getLore()));
                        psCat.setString(8, cat.getStartDate());
                        psCat.setString(9, cat.getEndDate());
                        psCat.addBatch();

                        for (Map.Entry<Integer, ShopItem> entry : cat.getItems().entrySet()) {
                            ShopItem item = entry.getValue();
                            psItem.setString(1, cat.getId());
                            psItem.setInt(2, entry.getKey());
                            psItem.setBytes(3, ItemSerializer.serialize(item.getItem()));
                            psItem.setDouble(4, item.getPrice());
                            psItem.setString(5, item.getCustomDisplayName());
                            psItem.setString(6, item.getCustomLore().isEmpty() ? null : String.join("\n", item.getCustomLore()));
                            psItem.setInt(7, item.getMaxStock());
                            psItem.setInt(8, item.getCurrentStock());
                            psItem.setBoolean(9, item.isAutoRestockEnabled());
                            psItem.setInt(10, item.getRestockIntervalMinutes());
                            psItem.setLong(11, item.getLastRestockTime());
                            psItem.addBatch();
                        }
                    }
                    psCat.executeBatch();
                    psItem.executeBatch();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save shop data to database", e);
        }
    }
}
