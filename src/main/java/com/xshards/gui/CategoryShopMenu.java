package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.manager.ShopManager;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Displays all items inside a specific {@link ShopCategory}.
 * Hides original item name/lore by default; players can hold SHIFT (sneak) or
 * Shift-Right-Click an item to inspect its exact original custom tooltip.
 */
public class CategoryShopMenu extends MenuHolder {
    private final XShards plugin;
    private final ShopCategory category;
    private final int backSlot;
    private boolean showAllOriginal = false;
    private final Set<Integer> inspectingSlots = new HashSet<>();

    public CategoryShopMenu(XShards plugin, ShopCategory category) {
        super(category.getSize(), ColorUtil.colorize(category.getTitle()));
        this.plugin = plugin;
        this.category = category;
        this.backSlot = category.getSize() - 1;
    }

    public void setShowAllOriginal(boolean showOriginal) {
        this.showAllOriginal = showOriginal;
        populate();
    }

    @Override
    public void populate() {
        inventory.clear();
        ShopManager shop = plugin.getShopManager();
        for (Map.Entry<Integer, ShopItem> entry : category.getItems().entrySet()) {
            int slot = entry.getKey();
            if (slot >= 0 && slot < inventory.getSize()) {
                boolean showOrig = showAllOriginal || inspectingSlots.contains(slot);
                ItemStack stack = showOrig
                        ? entry.getValue().getItem()
                        : shop.buildDisplayItem(entry.getValue(), false);
                inventory.setItem(slot, stack);
            }
        }
        if (category.getItem(backSlot) == null) {
            ItemStack back = new ItemStack(Material.ARROW);
            ItemMeta meta = back.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtil.colorize("&e« Back to Categories"));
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
            new ShopMenu(plugin).open(player);
            return;
        }

        ShopItem item = category.getItem(slot);
        if (item == null) {
            return;
        }

        // Shift-Right-Click toggles inspecting the exact original item tooltip in-place
        if (event.getClick() == ClickType.SHIFT_RIGHT) {
            if (!inspectingSlots.remove(slot)) {
                inspectingSlots.add(slot);
            }
            populate();
            return;
        }

        if (!item.isInStock()) {
            player.sendMessage(ColorUtil.colorize("&cThis item is currently out of stock!"));
            return;
        }

        int required = (int) Math.ceil(item.getPrice());
        if (plugin.getShardManager().getShards(player) < required) {
            plugin.getMessageManager().send(player, "shop.insufficient-shards",
                    "{price}", ShopManager.formatPrice(item.getPrice()));
            return;
        }

        new ConfirmPurchaseMenu(plugin, category, item).open(player);
    }
}
