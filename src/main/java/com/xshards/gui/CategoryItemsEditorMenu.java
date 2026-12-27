package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.Map;

/**
 * Allows admins to visually add items (click empty slot while holding item)
 * or edit existing items inside a {@link ShopCategory}.
 */
public class CategoryItemsEditorMenu extends MenuHolder {
    private final XShards plugin;
    private final ShopCategory category;
    private final int backSlot;

    public CategoryItemsEditorMenu(XShards plugin, ShopCategory category) {
        super(category.getSize(), ColorUtil.colorize("&dEdit Items: &f" + category.getId()));
        this.plugin = plugin;
        this.category = category;
        this.backSlot = category.getSize() - 1;
    }

    @Override
    public void populate() {
        inventory.clear();
        for (Map.Entry<Integer, ShopItem> entry : category.getItems().entrySet()) {
            int slot = entry.getKey();
            if (slot >= 0 && slot < inventory.getSize()) {
                inventory.setItem(slot, plugin.getShopManager().buildDisplayItem(entry.getValue(), true));
            }
        }
        if (category.getItem(backSlot) == null) {
            ItemStack back = new ItemStack(Material.ARROW);
            ItemMeta meta = back.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtil.colorize("&e« Back to Shop Editor"));
                meta.setLore(ColorUtil.colorize(Arrays.asList("&7Tip: Click any empty slot while", "&7holding an item to add it!")));
                back.setItemMeta(meta);
            }
            inventory.setItem(backSlot, back);
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        if (slot == backSlot && category.getItem(backSlot) == null) {
            new ShopEditorMenu(plugin).open(player);
            return;
        }

        ShopItem existing = category.getItem(slot);
        if (existing != null) {
            new ItemEditorMenu(plugin, category, slot, existing).open(player);
            return;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType() == Material.AIR) {
            player.sendMessage(ColorUtil.colorize("&eHold an item in your main hand and click an empty slot to add it!"));
            return;
        }

        ItemStack toAdd = hand.clone();
        plugin.getChatPromptManager().prompt(player, "Enter shard price for this item:", input -> {
            try {
                double price = Double.parseDouble(input);
                if (price > 0) {
                    category.setItem(slot, new ShopItem(toAdd, price));
                    plugin.getShopManager().saveAllAsync();
                    player.sendMessage(ColorUtil.colorize("&aAdded item to slot &e" + slot + " &afor &d" + input + " &ashards!"));
                }
            } catch (NumberFormatException e) {
                player.sendMessage(ColorUtil.colorize("&cInvalid price."));
            }
            new CategoryItemsEditorMenu(plugin, category).open(player);
        });
    }
}
