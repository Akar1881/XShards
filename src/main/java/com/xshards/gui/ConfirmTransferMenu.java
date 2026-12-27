package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.UUID;

public class ConfirmTransferMenu extends MenuHolder {
    private static final int CONFIRM_SLOT = 2;
    private static final int INFO_SLOT = 4;
    private static final int CANCEL_SLOT = 6;

    private final XShards plugin;
    private final UUID recipientUuid;
    private final String recipientName;
    private final int amount;

    public ConfirmTransferMenu(XShards plugin, Player recipient, int amount) {
        super(9, ColorUtil.colorize(plugin.getConfig().getString("transfer.confirm-title", "&6&lConfirm Transfer")));
        this.plugin = plugin;
        this.recipientUuid = recipient.getUniqueId();
        this.recipientName = recipient.getName();
        this.amount = amount;
    }

    @Override
    public void populate() {
        ItemStack confirm = new ItemStack(Material.LIME_WOOL);
        ItemMeta confirmMeta = confirm.getItemMeta();
        if (confirmMeta != null) {
            confirmMeta.setDisplayName(ColorUtil.colorize("&a&lConfirm Transfer"));
            confirmMeta.setLore(Arrays.asList(
                    ColorUtil.colorize("&7Recipient: &e" + recipientName),
                    ColorUtil.colorize("&7Amount: &d" + amount + " &fShards")
            ));
            confirm.setItemMeta(confirmMeta);
        }

        ItemStack info = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta infoMeta = info.getItemMeta();
        if (infoMeta != null) {
            infoMeta.setDisplayName(ColorUtil.colorize("&d&lShard Transfer"));
            infoMeta.setLore(Arrays.asList(
                    ColorUtil.colorize("&7To: &e" + recipientName),
                    ColorUtil.colorize("&7Amount: &d" + ColorUtil.formatNumber(amount))
            ));
            info.setItemMeta(infoMeta);
        }

        ItemStack cancel = new ItemStack(Material.RED_WOOL);
        ItemMeta cancelMeta = cancel.getItemMeta();
        if (cancelMeta != null) {
            cancelMeta.setDisplayName(ColorUtil.colorize("&c&lCancel"));
            cancel.setItemMeta(cancelMeta);
        }

        inventory.setItem(CONFIRM_SLOT, confirm);
        inventory.setItem(INFO_SLOT, info);
        inventory.setItem(CANCEL_SLOT, cancel);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player sender = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        if (slot == CONFIRM_SLOT) {
            Player recipient = Bukkit.getPlayer(recipientUuid);
            if (recipient == null || !recipient.isOnline()) {
                plugin.getMessageManager().send(sender, "transfer.recipient-offline");
                sender.closeInventory();
                return;
            }
            if (!plugin.getShardManager().removeShards(sender, amount)) {
                plugin.getMessageManager().send(sender, "transfer.insufficient",
                        "{amount}", String.valueOf(amount));
                sender.closeInventory();
                return;
            }
            plugin.getShardManager().addShards(recipient, amount);
            plugin.getMessageManager().send(sender, "transfer.success-sender",
                    "{player}", recipient.getName(),
                    "{amount}", String.valueOf(amount));
            plugin.getMessageManager().send(recipient, "transfer.success-recipient",
                    "{player}", sender.getName(),
                    "{amount}", String.valueOf(amount));
            sender.closeInventory();
        } else if (slot == CANCEL_SLOT) {
            plugin.getMessageManager().send(sender, "transfer.cancelled");
            sender.closeInventory();
        }
    }
}
