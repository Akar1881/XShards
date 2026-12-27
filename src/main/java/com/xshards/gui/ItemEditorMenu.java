package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.manager.ShopManager;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/**
 * Visual editor for a single {@link ShopItem}: price, stock limit,
 * manual restock (with confirmation), optional auto-restock toggle & interval,
 * display name, visual Lore Editor GUI, and delete (with confirmation).
 */
public class ItemEditorMenu extends MenuHolder {
    private final XShards plugin;
    private final ShopCategory category;
    private final int itemSlot;
    private final ShopItem item;

    public ItemEditorMenu(XShards plugin, ShopCategory category, int itemSlot, ShopItem item) {
        super(27, ColorUtil.colorize("&dEdit Item (Slot " + itemSlot + ")"));
        this.plugin = plugin;
        this.category = category;
        this.itemSlot = itemSlot;
        this.item = item;
    }

    @Override
    public void populate() {
        inventory.clear();
        inventory.setItem(4, plugin.getShopManager().buildDisplayItem(item, false));

        inventory.setItem(10, button(Material.GOLD_INGOT, "&eEdit Price",
                "&7Current: &d" + ShopManager.formatPrice(item.getPrice()) + " Shards"));
        inventory.setItem(11, button(Material.CHEST, "&eSet Max Stock",
                "&7Current: &f" + (item.isUnlimited() ? "Unlimited (-1)" : item.getCurrentStock() + "/" + item.getMaxStock()),
                "&7Set -1 for unlimited, or e.g. 1000"));
        inventory.setItem(12, button(Material.EMERALD, "&aReset Stock Now",
                "&7Immediately refills stock to max"));
        inventory.setItem(13, button(item.isAutoRestockEnabled() ? Material.LIME_DYE : Material.GRAY_DYE,
                "&eAuto-Restock: " + (item.isAutoRestockEnabled() ? "&aENABLED" : "&cDISABLED"),
                "&7Click to toggle automatic restocking"));
        inventory.setItem(14, button(Material.CLOCK, "&eAuto-Restock Interval",
                "&7Current: &f" + (item.getRestockIntervalMinutes() > 0 ? item.getRestockIntervalMinutes() + " min" : "Not set (0)")));
        inventory.setItem(15, button(Material.NAME_TAG, "&eEdit Display Name",
                "&7Supports & and &#RRGGBB"));
        inventory.setItem(16, button(Material.BOOK, "&eOpen Lore Editor GUI",
                "&7Add, edit, reorder, and backspace lore lines!"));

        inventory.setItem(18, button(Material.ARROW, "&e« Back to Category"));
        inventory.setItem(26, button(Material.BARRIER, "&c&lDelete Item"));
    }

    private ItemStack button(Material mat, String name, String... lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
            meta.setLore(ColorUtil.colorize(Arrays.asList(lore)));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        Runnable reopen = () -> new ItemEditorMenu(plugin, category, itemSlot, item).open(player);

        switch (slot) {
            case 10:
                plugin.getChatPromptManager().prompt(player, "Enter new price:", input -> {
                    try {
                        double p = Double.parseDouble(input);
                        if (p > 0) {
                            item.setPrice(p);
                            plugin.getShopManager().saveAllAsync();
                        }
                    } catch (NumberFormatException ignored) {
                    }
                    reopen.run();
                }, reopen);
                break;
            case 11:
                plugin.getChatPromptManager().prompt(player, "Enter max stock (-1 for unlimited, e.g. 1000):", input -> {
                    try {
                        int max = Integer.parseInt(input);
                        item.setMaxStock(max);
                        item.restock();
                        plugin.getShopManager().saveAllAsync();
                    } catch (NumberFormatException ignored) {
                    }
                    reopen.run();
                }, reopen);
                break;
            case 12:
                ActionConfirmMenu.request(plugin, player, "restock", "&bConfirm Reset Stock",
                        "Reset stock for item in slot " + itemSlot, () -> {
                            item.restock();
                            plugin.getShopManager().saveAllAsync();
                            player.sendMessage(ColorUtil.colorize("&aStock reset!"));
                            reopen.run();
                        }, reopen);
                break;
            case 13:
                item.setAutoRestockEnabled(!item.isAutoRestockEnabled());
                plugin.getShopManager().saveAllAsync();
                populate();
                break;
            case 14:
                plugin.getChatPromptManager().prompt(player, "Enter auto-restock interval in minutes (e.g. 1440 = 24h):", input -> {
                    try {
                        int mins = Integer.parseInt(input);
                        item.setRestockIntervalMinutes(Math.max(0, mins));
                        plugin.getShopManager().saveAllAsync();
                    } catch (NumberFormatException ignored) {
                    }
                    reopen.run();
                }, reopen);
                break;
            case 15:
                plugin.getChatPromptManager().prompt(player, "Enter display name (or 'clear'):", input -> {
                    item.setCustomDisplayName(input.equalsIgnoreCase("clear") ? null : input);
                    plugin.getShopManager().saveAllAsync();
                    reopen.run();
                }, reopen);
                break;
            case 16:
                new LoreEditorMenu(plugin, category, itemSlot, item).open(player);
                break;
            case 18:
                new CategoryItemsEditorMenu(plugin, category).open(player);
                break;
            case 26:
                ActionConfirmMenu.request(plugin, player, "delete", "&cConfirm Delete Item",
                        "Delete item in slot " + itemSlot + " from " + category.getId(), () -> {
                            category.removeItem(itemSlot);
                            plugin.getShopManager().saveAllAsync();
                            new CategoryItemsEditorMenu(plugin, category).open(player);
                        }, reopen);
                break;
            default:
                break;
        }
    }
}
