package com.xshards.command;

import com.xshards.XShards;
import com.xshards.gui.ConfirmTransferMenu;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles /shards [balance|give|remove|set|pay] for both players and console.
 */
public class ShardsCommand implements TabExecutor {
    private final XShards plugin;

    public ShardsCommand(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                plugin.getMessageManager().send(sender, "shards.usage");
                return true;
            }
            Player player = (Player) sender;
            if (!player.hasPermission("xshards.use")) {
                plugin.getMessageManager().send(player, "command.no-permission");
                return true;
            }
            int balance = plugin.getShardManager().getShards(player);
            plugin.getMessageManager().send(player, "shards.balance", "{amount}", String.valueOf(balance));
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "balance":
            case "bal":
                handleBalance(sender, args);
                return true;
            case "give":
                handleModify(sender, args, "give");
                return true;
            case "remove":
            case "take":
                handleModify(sender, args, "remove");
                return true;
            case "set":
                handleModify(sender, args, "set");
                return true;
            case "pay":
                handlePay(sender, args);
                return true;
            default:
                plugin.getMessageManager().send(sender, "shards.usage");
                return true;
        }
    }

    private void handleBalance(CommandSender sender, String[] args) {
        if (args.length == 1) {
            if (!(sender instanceof Player)) {
                plugin.getMessageManager().send(sender, "command.only-player");
                return;
            }
            Player p = (Player) sender;
            plugin.getMessageManager().send(p, "shards.balance",
                    "{amount}", String.valueOf(plugin.getShardManager().getShards(p)));
            return;
        }
        if (!sender.hasPermission("xshards.admin")) {
            plugin.getMessageManager().send(sender, "command.no-permission");
            return;
        }
        OfflinePlayer target = resolvePlayer(args[1]);
        if (target == null) {
            plugin.getMessageManager().send(sender, "command.player-not-found", "{player}", args[1]);
            return;
        }
        plugin.getMessageManager().send(sender, "shards.balance-other",
                "{player}", target.getName() != null ? target.getName() : args[1],
                "{amount}", String.valueOf(plugin.getShardManager().getShards(target)));
    }

    private void handleModify(CommandSender sender, String[] args, String action) {
        if (!sender.hasPermission("xshards.admin")) {
            plugin.getMessageManager().send(sender, "command.no-permission");
            return;
        }
        if (args.length < 3) {
            plugin.getMessageManager().send(sender, "shards.usage");
            return;
        }
        OfflinePlayer target = resolvePlayer(args[1]);
        if (target == null) {
            plugin.getMessageManager().send(sender, "command.player-not-found", "{player}", args[1]);
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
            if (amount < 0 || (!"set".equals(action) && amount == 0)) {
                plugin.getMessageManager().send(sender, "command.invalid-number");
                return;
            }
        } catch (NumberFormatException e) {
            plugin.getMessageManager().send(sender, "command.invalid-number");
            return;
        }

        String targetName = target.getName() != null ? target.getName() : args[1];
        String senderName = sender instanceof Player ? sender.getName() : "Console";

        if ("give".equals(action)) {
            plugin.getShardManager().addShards(target, amount);
            plugin.getMessageManager().send(sender, "shards.given",
                    "{player}", targetName, "{amount}", String.valueOf(amount));
            if (target.isOnline() && target.getPlayer() != null) {
                plugin.getMessageManager().send(target.getPlayer(), "shards.received",
                        "{sender}", senderName, "{amount}", String.valueOf(amount));
            }
        } else if ("remove".equals(action)) {
            int current = plugin.getShardManager().getShards(target);
            int actualRemoved = Math.min(current, amount);
            plugin.getShardManager().setShards(target, current - actualRemoved);
            plugin.getMessageManager().send(sender, "shards.removed",
                    "{player}", targetName, "{amount}", String.valueOf(actualRemoved));
            if (target.isOnline() && target.getPlayer() != null) {
                plugin.getMessageManager().send(target.getPlayer(), "shards.taken",
                        "{amount}", String.valueOf(actualRemoved));
            }
        } else if ("set".equals(action)) {
            plugin.getShardManager().setShards(target, amount);
            plugin.getMessageManager().send(sender, "shards.set-admin",
                    "{player}", targetName, "{amount}", String.valueOf(amount));
            if (target.isOnline() && target.getPlayer() != null) {
                plugin.getMessageManager().send(target.getPlayer(), "shards.set-target",
                        "{amount}", String.valueOf(amount));
            }
        }
    }

    private void handlePay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.getMessageManager().send(sender, "command.only-player");
            return;
        }
        Player player = (Player) sender;
        if (!plugin.getConfig().getBoolean("transfer.enabled", true)) {
            plugin.getMessageManager().send(player, "transfer.disabled");
            return;
        }
        if (!player.hasPermission("xshards.transfer")) {
            plugin.getMessageManager().send(player, "command.no-permission");
            return;
        }
        if (args.length < 3) {
            plugin.getMessageManager().send(player, "transfer.usage");
            return;
        }
        Player recipient = Bukkit.getPlayerExact(args[1]);
        if (recipient == null) {
            plugin.getMessageManager().send(player, "command.player-not-found", "{player}", args[1]);
            return;
        }
        if (recipient.getUniqueId().equals(player.getUniqueId())) {
            plugin.getMessageManager().send(player, "transfer.cannot-self");
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            plugin.getMessageManager().send(player, "command.invalid-number");
            return;
        }
        int min = Math.max(1, plugin.getConfig().getInt("transfer.min-amount", 1));
        int max = plugin.getConfig().getInt("transfer.max-amount", 0);
        if (amount < min) {
            plugin.getMessageManager().send(player, "transfer.invalid-amount", "{min}", String.valueOf(min));
            return;
        }
        if (max > 0 && amount > max) {
            plugin.getMessageManager().send(player, "transfer.max-amount-exceeded", "{max}", String.valueOf(max));
            return;
        }
        if (plugin.getShardManager().getShards(player) < amount) {
            plugin.getMessageManager().send(player, "transfer.insufficient", "{amount}", String.valueOf(amount));
            return;
        }
        new ConfirmTransferMenu(plugin, recipient, amount).open(player);
    }

    @SuppressWarnings("deprecation")
    private OfflinePlayer resolvePlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
        return (offline.hasPlayedBefore() || offline.isOnline()) ? offline : null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            subs.add("balance");
            if (sender.hasPermission("xshards.transfer")) {
                subs.add("pay");
            }
            if (sender.hasPermission("xshards.admin")) {
                subs.addAll(Arrays.asList("give", "remove", "set"));
            }
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 3 && Arrays.asList("give", "remove", "set", "pay").contains(args[0].toLowerCase())) {
            return Arrays.asList("10", "50", "100", "500");
        }
        return Collections.emptyList();
    }
}
