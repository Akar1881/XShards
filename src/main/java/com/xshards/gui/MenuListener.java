package com.xshards.gui;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.InventoryHolder;

/**
 * Centralized GUI event guard.
 * Cancels all item movement on locked menus, and restricts drag-and-drop menus
 * strictly to rearranging within the top inventory.
 */
public class MenuListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof MenuHolder)) {
            return;
        }
        MenuHolder menu = (MenuHolder) holder;
        if (menu.allowDragAndDrop()) {
            // Only allow moving items strictly inside the top inventory (no shift-click to player inv)
            boolean clickedTop = event.getClickedInventory() != null
                    && event.getClickedInventory() == event.getView().getTopInventory();
            if (!clickedTop || event.isShiftClick()
                    || event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY
                    || event.getAction() == InventoryAction.COLLECT_TO_CURSOR
                    || event.getAction() == InventoryAction.HOTBAR_SWAP
                    || event.getAction() == InventoryAction.HOTBAR_MOVE_AND_READD) {
                event.setCancelled(true);
            }
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() == null) {
            return;
        }
        if (event.getClickedInventory() == event.getView().getTopInventory()) {
            menu.handleClick(event);
        } else if (event.getClickedInventory() == event.getView().getBottomInventory()) {
            menu.handleBottomClick(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof MenuHolder)) {
            return;
        }
        MenuHolder menu = (MenuHolder) holder;
        if (!menu.allowDragAndDrop()) {
            event.setCancelled(true);
            return;
        }
        int topSize = event.getView().getTopInventory().getSize();
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= topSize) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof MenuHolder) {
            ((MenuHolder) holder).handleClose(event);
        }
    }

    @EventHandler
    public void onToggleSneak(PlayerToggleSneakEvent event) {
        InventoryHolder holder = event.getPlayer().getOpenInventory().getTopInventory().getHolder();
        if (holder instanceof CategoryShopMenu) {
            ((CategoryShopMenu) holder).setShowAllOriginal(event.isSneaking());
        }
    }
}
