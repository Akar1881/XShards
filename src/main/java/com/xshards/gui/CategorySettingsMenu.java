package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.model.ShopCategory;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/**
 * In-game settings editor for a single {@link ShopCategory}.
 */
public class CategorySettingsMenu extends MenuHolder {
    private final XShards plugin;
    private final ShopCategory category;

    public CategorySettingsMenu(XShards plugin, ShopCategory category) {
        super(27, ColorUtil.colorize("&bEdit Category: &f" + category.getId()));
        this.plugin = plugin;
        this.category = category;
    }

    @Override
    public void populate() {
        inventory.clear();
        inventory.setItem(10, button(Material.NAME_TAG, "&eChange Display Name",
                "&7Current: " + category.getDisplayName()));
        inventory.setItem(11, button(Material.COMPASS, "&eArrange Slot (Drag & Drop)",
                "&7Current slot: &f" + category.getSlot(), "&7Opens drag-and-drop slot arranger"));
        inventory.setItem(12, button(Material.CHEST, "&eCycle Menu Size (9-54)",
                "&7Current size: &f" + category.getSize() + " slots"));
        inventory.setItem(13, button(category.getIcon().getType(), "&eSet Icon From Hand",
                "&7Hold an item and click to set icon"));
        inventory.setItem(14, button(Material.CLOCK, "&eSet Start Date",
                "&7Current: &f" + (category.getStartDate() != null ? category.getStartDate() : "Always"),
                "&7Format: &eYYYY-MM-DD &7or &eclear"));
        inventory.setItem(15, button(Material.REDSTONE_TORCH, "&eSet End Date",
                "&7Current: &f" + (category.getEndDate() != null ? category.getEndDate() : "Always"),
                "&7Format: &eYYYY-MM-DD &7or &eclear"));
        inventory.setItem(16, button(Material.NETHER_STAR, "&aRestock Category",
                "&7Resets stock for all items in this category"));

        inventory.setItem(18, button(Material.ARROW, "&e« Back to Shop Editor"));
        inventory.setItem(26, button(Material.BARRIER, "&c&lDelete Category", "&7Permanently removes this category"));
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
        Runnable reopen = () -> new CategorySettingsMenu(plugin, category).open(player);

        switch (slot) {
            case 10:
                plugin.getChatPromptManager().prompt(player, "Enter new category display name (supports & and &#RRGGBB):", input -> {
                    category.setDisplayName(input);
                    category.setTitle(input);
                    plugin.getShopManager().saveAllAsync();
                    reopen.run();
                }, reopen);
                break;
            case 11:
                new SlotArrangeMenu(plugin, null).open(player);
                break;
            case 12:
                int nextSize = category.getSize() >= 54 ? 9 : category.getSize() + 9;
                category.setSize(nextSize);
                plugin.getShopManager().saveAllAsync();
                populate();
                break;
            case 13:
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand != null && hand.getType() != Material.AIR) {
                    category.setIcon(hand);
                    plugin.getShopManager().saveAllAsync();
                    populate();
                } else {
                    player.sendMessage(ColorUtil.colorize("&cHold an item in your main hand first!"));
                }
                break;
            case 14:
                plugin.getChatPromptManager().prompt(player, "Enter start date (YYYY-MM-DD or YYYY-MM-DD HH:mm) or 'clear':", input -> {
                    category.setStartDate(input.equalsIgnoreCase("clear") ? null : input);
                    plugin.getShopManager().saveAllAsync();
                    reopen.run();
                }, reopen);
                break;
            case 15:
                plugin.getChatPromptManager().prompt(player, "Enter end date (YYYY-MM-DD or YYYY-MM-DD HH:mm) or 'clear':", input -> {
                    category.setEndDate(input.equalsIgnoreCase("clear") ? null : input);
                    plugin.getShopManager().saveAllAsync();
                    reopen.run();
                }, reopen);
                break;
            case 16:
                ActionConfirmMenu.request(plugin, player, "restock", "&bConfirm Category Restock",
                        "Restock all items in " + category.getId(), () -> {
                            category.restockAll();
                            plugin.getShopManager().saveAllAsync();
                            player.sendMessage(ColorUtil.colorize("&aRestocked all items in &e" + category.getId() + "&a!"));
                            reopen.run();
                        }, reopen);
                break;
            case 18:
                new ShopEditorMenu(plugin).open(player);
                break;
            case 26:
                ActionConfirmMenu.request(plugin, player, "delete", "&cConfirm Delete Category",
                        "Permanently delete category '" + category.getId() + "'", () -> {
                            plugin.getShopManager().deleteCategory(category.getId());
                            player.sendMessage(ColorUtil.colorize("&cDeleted category &e" + category.getId() + "&c."));
                            new ShopEditorMenu(plugin).open(player);
                        }, reopen);
                break;
            default:
                break;
        }
    }

    @Override
    public void handleBottomClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (clicked != null && clicked.getType() != Material.AIR) {
            category.setIcon(clicked);
            plugin.getShopManager().saveAllAsync();
            event.getWhoClicked().sendMessage(ColorUtil.colorize("&aUpdated category icon to &e" + clicked.getType().name() + "&a!"));
            populate();
        }
    }
}
