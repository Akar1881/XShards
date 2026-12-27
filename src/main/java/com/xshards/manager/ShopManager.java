package com.xshards.manager;

import com.xshards.XShards;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.storage.DatabaseManager;
import com.xshards.util.ColorUtil;
import com.xshards.util.ItemSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Manages the categorized Shard Shop, limited-time category schedules,
 * per-item stock limits, automatic restocking, and YAML persistence (shops.yml).
 */
public class ShopManager {
    private final XShards plugin;
    private final File shopsFile;
    private final Map<String, ShopCategory> categories = new LinkedHashMap<>();

    private int mainMenuSize = 27;
    private String mainMenuTitle = "&6&lShard Shop";
    private BukkitTask restockTask;

    public ShopManager(XShards plugin, DatabaseManager db) {
        this.plugin = plugin;
        this.shopsFile = new File(plugin.getDataFolder(), "shops.yml");
        loadAll();
        startRestockTask();
    }

    public int getMainMenuSize() {
        return mainMenuSize;
    }

    public void setMainMenuSize(int size) {
        this.mainMenuSize = ShopCategory.normalizeSize(size);
        saveAllAsync();
    }

    public String getShopTitle() {
        return ColorUtil.colorize(mainMenuTitle);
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
        for (int i = 0; i < mainMenuSize; i++) {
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
        // Start from a clean base of the same material/amount so the original item's
        // custom name, lore, and hidden tooltips are never leaked in the shop view.
        ItemStack original = shopItem.getItem();
        ItemStack display = new ItemStack(original.getType(), original.getAmount());
        ItemMeta meta = display.getItemMeta();
        if (meta == null) {
            return display;
        }
        // Preserve custom model data if present on the original item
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
            finalLore.add(ColorUtil.colorize("&8Shift-Right-Click to inspect original item"));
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
        // Check every 60 seconds for items needing automatic restock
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
        if (!shopsFile.exists()) {
            createDefaultCategories();
            saveAllSync();
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(shopsFile);
        this.mainMenuSize = ShopCategory.normalizeSize(yaml.getInt("main-menu.size", 27));
        this.mainMenuTitle = yaml.getString("main-menu.title", "&6&lShard Shop");

        ConfigurationSection catSec = yaml.getConfigurationSection("categories");
        if (catSec == null) {
            return;
        }

        for (String catId : catSec.getKeys(false)) {
            ConfigurationSection c = catSec.getConfigurationSection(catId);
            if (c == null) continue;

            String name = c.getString("name", "&e" + catId);
            int slot = c.getInt("slot", 0);
            int size = c.getInt("size", 27);
            ItemStack icon = decodeItem(c.getString("icon-base64"), Material.matchMaterial(c.getString("icon", "CHEST")));

            ShopCategory category = new ShopCategory(catId, name, slot, size, icon);
            category.setTitle(c.getString("title", name));
            category.setLore(c.getStringList("lore"));
            category.setStartDate(c.getString("schedule.start", null));
            category.setEndDate(c.getString("schedule.end", null));

            ConfigurationSection itemsSec = c.getConfigurationSection("items");
            if (itemsSec != null) {
                for (String slotKey : itemsSec.getKeys(false)) {
                    try {
                        int itemSlot = Integer.parseInt(slotKey);
                        ConfigurationSection is = itemsSec.getConfigurationSection(slotKey);
                        if (is == null) continue;

                        ItemStack stack = decodeItem(is.getString("item-base64"), Material.matchMaterial(is.getString("material", "STONE")));
                        if (stack == null) continue;

                        double price = is.getDouble("price", 10.0);
                        ShopItem shopItem = new ShopItem(stack, price);
                        shopItem.setCustomDisplayName(is.getString("display-name", null));
                        List<String> lore = is.getStringList("lore");
                        if (!lore.isEmpty()) {
                            shopItem.setCustomLore(lore);
                        }
                        shopItem.setMaxStock(is.getInt("stock.max", -1));
                        shopItem.setCurrentStock(is.getInt("stock.current", shopItem.getMaxStock()));
                        shopItem.setAutoRestockEnabled(is.getBoolean("stock.auto-restock-enabled", false));
                        shopItem.setRestockIntervalMinutes(is.getInt("stock.restock-interval-minutes", 0));
                        shopItem.setLastRestockTime(is.getLong("stock.last-restock", 0L));

                        category.setItem(itemSlot, shopItem);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            categories.put(category.getId(), category);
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
        star.setRestockIntervalMinutes(1440);
        christmas.setItem(13, star);
        categories.put(christmas.getId(), christmas);
    }

    public void saveAllAsync() {
        YamlConfiguration snapshot = buildYamlSnapshot();
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> writeYaml(snapshot));
        } else {
            writeYaml(snapshot);
        }
    }

    public void saveAllSync() {
        writeYaml(buildYamlSnapshot());
    }

    private YamlConfiguration buildYamlSnapshot() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("main-menu.size", mainMenuSize);
        yaml.set("main-menu.title", mainMenuTitle);

        for (ShopCategory cat : categories.values()) {
            String base = "categories." + cat.getId();
            yaml.set(base + ".name", cat.getDisplayName());
            yaml.set(base + ".title", cat.getTitle());
            yaml.set(base + ".slot", cat.getSlot());
            yaml.set(base + ".size", cat.getSize());
            yaml.set(base + ".icon", cat.getIcon().getType().name());
            yaml.set(base + ".icon-base64", encodeItem(cat.getIcon()));
            yaml.set(base + ".lore", cat.getLore());
            if (cat.getStartDate() != null) {
                yaml.set(base + ".schedule.start", cat.getStartDate());
            }
            if (cat.getEndDate() != null) {
                yaml.set(base + ".schedule.end", cat.getEndDate());
            }

            for (Map.Entry<Integer, ShopItem> entry : cat.getItems().entrySet()) {
                String ib = base + ".items." + entry.getKey();
                ShopItem item = entry.getValue();
                yaml.set(ib + ".material", item.getItem().getType().name());
                yaml.set(ib + ".item-base64", encodeItem(item.getItem()));
                yaml.set(ib + ".price", item.getPrice());
                if (item.getCustomDisplayName() != null) {
                    yaml.set(ib + ".display-name", item.getCustomDisplayName());
                }
                if (!item.getCustomLore().isEmpty()) {
                    yaml.set(ib + ".lore", item.getCustomLore());
                }
                yaml.set(ib + ".stock.max", item.getMaxStock());
                yaml.set(ib + ".stock.current", item.getCurrentStock());
                yaml.set(ib + ".stock.auto-restock-enabled", item.isAutoRestockEnabled());
                yaml.set(ib + ".stock.restock-interval-minutes", item.getRestockIntervalMinutes());
                yaml.set(ib + ".stock.last-restock", item.getLastRestockTime());
            }
        }
        return yaml;
    }

    private synchronized void writeYaml(YamlConfiguration yaml) {
        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            yaml.save(shopsFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save shops.yml", e);
        }
    }

    private String encodeItem(ItemStack item) {
        return Base64.getEncoder().encodeToString(ItemSerializer.serialize(item));
    }

    private ItemStack decodeItem(String base64, Material fallback) {
        if (base64 != null && !base64.isEmpty()) {
            try {
                ItemStack decoded = ItemSerializer.deserialize(Base64.getDecoder().decode(base64));
                if (decoded != null) {
                    return decoded;
                }
            } catch (Exception ignored) {
            }
        }
        return new ItemStack(fallback != null ? fallback : Material.CHEST);
    }
}
