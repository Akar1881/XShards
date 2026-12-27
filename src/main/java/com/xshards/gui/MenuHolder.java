package com.xshards.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Base class for all XShards GUI menus.
 * Using a custom {@link InventoryHolder} guarantees that clicks and drags
 * are strictly bound to the menu instance and can never be spoofed by renamed chests.
 */
public abstract class MenuHolder implements InventoryHolder {
    protected final Inventory inventory;

    protected MenuHolder(int size, String title) {
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public abstract void populate();

    public abstract void handleClick(InventoryClickEvent event);

    public void open(Player player) {
        populate();
        player.openInventory(inventory);
    }
}
