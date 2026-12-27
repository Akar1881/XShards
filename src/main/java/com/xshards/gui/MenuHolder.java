package com.xshards.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Base class for all XShards GUI menus.
 * Supports both locked menus and drag-and-drop arrangement menus.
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

    public boolean allowDragAndDrop() {
        return false;
    }

    public abstract void populate();

    public abstract void handleClick(InventoryClickEvent event);

    public void handleBottomClick(InventoryClickEvent event) {
    }

    public void handleClose(InventoryCloseEvent event) {
    }

    public void open(Player player) {
        populate();
        player.openInventory(inventory);
    }
}
