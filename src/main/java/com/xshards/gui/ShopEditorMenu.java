package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.manager.ShopManager;
import com.xshards.model.ShopCategory;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/**
 * Main in-game visual Shop Editor GUI (/store editor).
 */
public class ShopEditorMenu extends MenuHolder {
    private static final int CREATE_SLOT = 45;
    private static final int ARRANGE_SLOT = 47;
    private static final int SIZE_MINUS_SLOT = 49;
    private static final int SIZE_PLUS_SLOT = 50;
    private static final int RESTOCK_ALL_SLOT = 53;

    private final XShards plugin;

    public ShopEditorMenu(XShards plugin) {
        super(54, ColorUtil.colorize("&d&lXShards Shop Editor"));
        this.plugin = plugin;
    }

    @Override
    public void populate() {
        inventory.clear();
        ShopManager shop = plugin.getShopManager();
        for (ShopCategory cat : shop.getCategories()) {
            int slot = cat.getSlot();
            if (slot >= 0 && slot < 45) {
                inventory.setItem(slot, shop.buildCategoryIcon(cat, true));
            }
        }

        inventory.setItem(CREATE_SLOT, button(Material.EMERALD, "&a&l+ Create Category",
                "&7Uses the item in your hand as icon", "&eClick to create a new category"));
        inventory.setItem(ARRANGE_SLOT, button(Material.COMPASS, "&e&lArrange Category Slots",
                "&7Drag & drop categories to any slot!", "&7Close = Save | Shift+Close = Cancel"));
        inventory.setItem(SIZE_MINUS_SLOT, button(Material.RED_CONCRETE, "&cMain Menu Size -9",
                "&7Current size: &e" + shop.getMainMenuSize() + " slots"));
        inventory.setItem(SIZE_PLUS_SLOT, button(Material.LIME_CONCRETE, "&aMain Menu Size +9",
                "&7Current size: &e" + shop.getMainMenuSize() + " slots"));
        inventory.setItem(RESTOCK_ALL_SLOT, button(Material.CLOCK, "&b&lRestock All Items",
                "&7Resets stock on every limited item"));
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
        ShopManager shop = plugin.getShopManager();

        if (slot == CREATE_SLOT) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            ItemStack icon = (hand != null && hand.getType() != Material.AIR) ? hand.clone() : new ItemStack(Material.CHEST);
            plugin.getChatPromptManager().prompt(player, "Enter new category ID (one word, e.g. christmas):", input -> {
                String id = input.toLowerCase().replaceAll("[^a-z0-9_-]", "");
                ShopCategory created = shop.createCategory(id, "&e&l" + input, icon);
                if (created == null) {
                    player.sendMessage(ColorUtil.colorize("&cCategory ID invalid or already exists!"));
                } else {
                    player.sendMessage(ColorUtil.colorize("&aCreated category &e" + created.getId() + "&a!"));
                }
                new ShopEditorMenu(plugin).open(player);
            }, () -> new ShopEditorMenu(plugin).open(player));
            return;
        }
        if (slot == ARRANGE_SLOT) {
            new SlotArrangeMenu(plugin, null).open(player);
            return;
        }
        if (slot == SIZE_MINUS_SLOT) {
            shop.setMainMenuSize(shop.getMainMenuSize() - 9);
            populate();
            return;
        }
        if (slot == SIZE_PLUS_SLOT) {
            shop.setMainMenuSize(shop.getMainMenuSize() + 9);
            populate();
            return;
        }
        if (slot == RESTOCK_ALL_SLOT) {
            ActionConfirmMenu.request(plugin, player, "restock", "&bConfirm Restock All",
                    "Restock ALL limited shop items", () -> {
                        shop.restockAll();
                        player.sendMessage(ColorUtil.colorize("&aAll limited shop items have been restocked!"));
                        new ShopEditorMenu(plugin).open(player);
                    }, () -> new ShopEditorMenu(plugin).open(player));
            return;
        }

        ShopCategory cat = shop.getCategoryAtSlot(slot, true);
        if (cat != null) {
            if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
                new CategorySettingsMenu(plugin, cat).open(player);
            } else {
                new CategoryItemsEditorMenu(plugin, cat).open(player);
            }
        }
    }
}
