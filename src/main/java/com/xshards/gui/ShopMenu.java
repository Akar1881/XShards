package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.manager.ShopManager;
import com.xshards.model.ShopCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * Main Shard Shop menu displaying all currently active categories.
 */
public class ShopMenu extends MenuHolder {
    private final XShards plugin;

    public ShopMenu(XShards plugin) {
        super(plugin.getShopManager().getMainMenuSize(), plugin.getShopManager().getShopTitle());
        this.plugin = plugin;
    }

    @Override
    public void populate() {
        inventory.clear();
        ShopManager shop = plugin.getShopManager();
        for (ShopCategory cat : shop.getCategories()) {
            if (!cat.isActiveNow()) {
                continue;
            }
            int slot = cat.getSlot();
            if (slot >= 0 && slot < inventory.getSize()) {
                inventory.setItem(slot, shop.buildCategoryIcon(cat, false));
            }
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        ShopCategory cat = plugin.getShopManager().getCategoryAtSlot(event.getRawSlot(), false);
        if (cat != null) {
            new CategoryShopMenu(plugin, cat).open(player);
        }
    }
}
