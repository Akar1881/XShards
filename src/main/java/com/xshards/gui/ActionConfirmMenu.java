package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Arrays;

/**
 * Reusable confirmation GUI with optional countdown delay (e.g., 5 seconds
 * for destructive actions like Delete or Restock) configured in config.yml.
 */
public class ActionConfirmMenu extends MenuHolder {
    private static final int CONFIRM_SLOT = 2;
    private static final int CANCEL_SLOT = 6;

    private final XShards plugin;
    private final String actionLabel;
    private final Runnable onConfirm;
    private final Runnable onCancel;
    private int secondsLeft;
    private BukkitTask countdownTask;

    public ActionConfirmMenu(XShards plugin, String title, String actionLabel,
                             int delaySeconds, Runnable onConfirm, Runnable onCancel) {
        super(9, ColorUtil.colorize(title));
        this.plugin = plugin;
        this.actionLabel = actionLabel;
        this.secondsLeft = Math.max(0, delaySeconds);
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    public static void request(XShards plugin, Player player, String configPrefix,
                               String title, String actionLabel,
                               Runnable onConfirm, Runnable onCancel) {
        boolean enabled = plugin.getConfig().getBoolean("confirmations." + configPrefix + "-enabled", true);
        if (!enabled || player.hasPermission("xshards.bypass.confirm")) {
            onConfirm.run();
            return;
        }
        int delay = plugin.getConfig().getInt("confirmations." + configPrefix + "-delay-seconds", 5);
        new ActionConfirmMenu(plugin, title, actionLabel, delay, onConfirm, onCancel).open(player);
    }

    @Override
    public void populate() {
        updateConfirmButton();
        ItemStack cancel = new ItemStack(Material.RED_WOOL);
        ItemMeta cm = cancel.getItemMeta();
        if (cm != null) {
            cm.setDisplayName(ColorUtil.colorize("&c&lCancel"));
            cm.setLore(ColorUtil.colorize(Arrays.asList("&7Go back without making changes")));
            cancel.setItemMeta(cm);
        }
        inventory.setItem(CANCEL_SLOT, cancel);

        if (secondsLeft > 0) {
            countdownTask = new BukkitRunnable() {
                @Override
                public void run() {
                    secondsLeft--;
                    updateConfirmButton();
                    if (secondsLeft <= 0) {
                        cancel();
                    }
                }
            }.runTaskTimer(plugin, 20L, 20L);
        }
    }

    private void updateConfirmButton() {
        boolean locked = secondsLeft > 0;
        ItemStack confirm = new ItemStack(locked ? Material.GRAY_WOOL : Material.LIME_WOOL);
        ItemMeta meta = confirm.getItemMeta();
        if (meta != null) {
            if (locked) {
                meta.setDisplayName(ColorUtil.colorize("&c&lWait " + secondsLeft + "s..."));
                meta.setLore(ColorUtil.colorize(Arrays.asList(
                        "&7Action: &f" + actionLabel,
                        "&7Safety delay to prevent mistakes")));
            } else {
                meta.setDisplayName(ColorUtil.colorize("&a&lClick to Confirm"));
                meta.setLore(ColorUtil.colorize(Arrays.asList("&7Action: &f" + actionLabel)));
            }
            confirm.setItemMeta(meta);
        }
        inventory.setItem(CONFIRM_SLOT, confirm);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot == CONFIRM_SLOT) {
            if (secondsLeft > 0) {
                return;
            }
            stopTask();
            onConfirm.run();
        } else if (slot == CANCEL_SLOT) {
            stopTask();
            if (onCancel != null) {
                onCancel.run();
            } else {
                event.getWhoClicked().closeInventory();
            }
        }
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        stopTask();
    }

    private void stopTask() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
    }
}
