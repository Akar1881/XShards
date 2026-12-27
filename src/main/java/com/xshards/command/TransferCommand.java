package com.xshards.command;

import com.xshards.XShards;
import com.xshards.gui.ConfirmTransferMenu;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class TransferCommand implements TabExecutor {
    private final XShards plugin;

    public TransferCommand(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.getMessageManager().send(sender, "command.only-player");
            return true;
        }
        Player player = (Player) sender;

        if (!plugin.getConfig().getBoolean("transfer.enabled", true)) {
            plugin.getMessageManager().send(player, "transfer.disabled");
            return true;
        }
        if (!player.hasPermission("xshards.transfer")) {
            plugin.getMessageManager().send(player, "command.no-permission");
            return true;
        }
        if (args.length < 2) {
            plugin.getMessageManager().send(player, "transfer.usage");
            return true;
        }

        Player recipient = Bukkit.getPlayerExact(args[0]);
        if (recipient == null) {
            plugin.getMessageManager().send(player, "command.player-not-found", "{player}", args[0]);
            return true;
        }
        if (recipient.getUniqueId().equals(player.getUniqueId())) {
            plugin.getMessageManager().send(player, "transfer.cannot-self");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            plugin.getMessageManager().send(player, "command.invalid-number");
            return true;
        }

        int min = Math.max(1, plugin.getConfig().getInt("transfer.min-amount", 1));
        int max = plugin.getConfig().getInt("transfer.max-amount", 0);
        if (amount < min) {
            plugin.getMessageManager().send(player, "transfer.invalid-amount", "{min}", String.valueOf(min));
            return true;
        }
        if (max > 0 && amount > max) {
            plugin.getMessageManager().send(player, "transfer.max-amount-exceeded", "{max}", String.valueOf(max));
            return true;
        }
        if (plugin.getShardManager().getShards(player) < amount) {
            plugin.getMessageManager().send(player, "transfer.insufficient", "{amount}", String.valueOf(amount));
            return true;
        }

        new ConfirmTransferMenu(plugin, recipient, amount).open(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> !n.equalsIgnoreCase(sender.getName()))
                    .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            return Arrays.asList("10", "50", "100");
        }
        return Collections.emptyList();
    }
}
