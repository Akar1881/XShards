package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;

/**
 * Drag-and-drop slot arrangement GUI for both Shop Categories and Category Items.
 * Close normally to SAVE new positions; hold SHIFT + Close to CANCEL.
 */
public class SlotArrangeMenu extends MenuHolder {
    private final XShards plugin;
    private final ShopCategory category; // null = arranging main menu categories
    private final NamespacedKey keyTag;
    private final Map<String, ShopItem> itemLookup = new HashMap<>();
    private org.bukkit.boss.BossBar hintBar;

    public SlotArrangeMenu(XShards plugin, ShopCategory category) {
        super(category == null ? plugin.getShopManager().getMainMenuSize() : category.getSize(),
                ColorUtil.colorize(category == null ? "&e&lDrag Category Slots" : "&e&lDrag Item Slots"));
        this.plugin = plugin;
        this.category = category;
        this.keyTag = new NamespacedKey(plugin, "arrange_key");
    }

    @Override
    public void open(Player player) {
        super.open(player);
        hintBar = org.bukkit.Bukkit.createBossBar(
                ColorUtil.colorize("&a&lClose = Save Slots &8| &c&lShift + Close = Cancel"),
                org.bukkit.boss.BarColor.YELLOW,
                org.bukkit.boss.BarStyle.SOLID);
        hintBar.addPlayer(player);
    }

    @Override
    public boolean allowDragAndDrop() {
        return true;
    }

    @Override
    public void populate() {
        inventory.clear();
        itemLookup.clear();

        if (category == null) {
            for (ShopCategory cat : plugin.getShopManager().getCategories()) {
                int slot = cat.getSlot();
                if (slot >= 0 && slot < inventory.getSize()) {
                    ItemStack icon = plugin.getShopManager().buildCategoryIcon(cat, false);
                    tag(icon, cat.getId());
                    inventory.setItem(slot, icon);
                }
            }
        } else {
            for (Map.Entry<Integer, ShopItem> entry : category.getItems().entrySet()) {
                int slot = entry.getKey();
                if (slot >= 0 && slot < inventory.getSize()) {
                    String id = "item_" + slot;
                    itemLookup.put(id, entry.getValue());
                    ItemStack display = plugin.getShopManager().buildDisplayItem(entry.getValue(), false);
                    tag(display, id);
                    inventory.setItem(slot, display);
                }
            }
        }
    }

    private void tag(ItemStack stack, String id) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(keyTag, PersistentDataType.STRING, id);
            stack.setItemMeta(meta);
        }
    }

    private String readTag(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR || !stack.hasItemMeta()) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer().get(keyTag, PersistentDataType.STRING);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        // Handled natively by Bukkit while MenuListener restricts movement to the top inventory.
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getPlayer();
        // Clear cursor so no GUI icon can ever leak into player inventory
        if (player.getItemOnCursor() != null && player.getItemOnCursor().getType() != Material.AIR) {
            player.setItemOnCursor(null);
        }

        if (hintBar != null) {
            hintBar.removeAll();
            hintBar = null;
        }
        if (player.isSneaking()) {
            player.sendMessage(ColorUtil.colorize("&cCancelled slot arrangement (Shift + Close)."));
            reopenPrevious(player);
            return;
        }

        if (category == null) {
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                String catId = readTag(inventory.getItem(slot));
                if (catId != null) {
                    ShopCategory cat = plugin.getShopManager().getCategory(catId);
                    if (cat != null) {
                        cat.setSlot(slot);
                    }
                }
            }
            plugin.getShopManager().saveAllAsync();
            player.sendMessage(ColorUtil.colorize("&aSaved new category slot positions!"));
        } else {
            Map<Integer, ShopItem> updated = new HashMap<>();
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                String itemId = readTag(inventory.getItem(slot));
                if (itemId != null && itemLookup.containsKey(itemId)) {
                    updated.put(slot, itemLookup.get(itemId));
                }
            }
            category.getItems().clear();
            category.getItems().putAll(updated);
            plugin.getShopManager().saveAllAsync();
            player.sendMessage(ColorUtil.colorize("&aSaved new item slot positions in &e" + category.getId() + "&a!"));
        }
        reopenPrevious(player);
    }

    private void reopenPrevious(Player player) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (category == null) {
                new ShopEditorMenu(plugin).open(player);
            } else {
                new CategoryItemsEditorMenu(plugin, category).open(player);
            }
        });
    }
}
