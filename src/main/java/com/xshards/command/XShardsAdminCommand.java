package com.xshards.command;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class XShardsAdminCommand implements TabExecutor {
    private final XShards plugin;

    public XShardsAdminCommand(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();
        if ("reload".equals(sub)) {
            if (!sender.hasPermission("xshards.admin")) {
                plugin.getMessageManager().send(sender, "command.no-permission");
                return true;
            }
            plugin.reloadPlugin();
            plugin.getMessageManager().send(sender, "xshards.reloaded");
            return true;
        }

        if ("info".equals(sub)) {
            sender.sendMessage(ColorUtil.colorize("&6XShards &fv" + plugin.getDescription().getVersion()
                    + " &7| Storage: &e" + plugin.getDatabaseManager().getStorageType().toUpperCase()));
            return true;
        }

        plugin.getMessageManager().send(sender, "xshards.unknown-command");
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ColorUtil.colorize("&6&m=========&r &6&lXShards Help &6&m========="));
        sender.sendMessage(ColorUtil.colorize("&e/shards &7- Check your shard balance"));
        sender.sendMessage(ColorUtil.colorize("&e/store &7- Open the shard shop"));
        sender.sendMessage(ColorUtil.colorize("&e/transfer <player> <amount> &7- Send shards (/shardspay)"));
        sender.sendMessage(ColorUtil.colorize("&e/leaderboard [page] &7- View top shard holders"));
        sender.sendMessage(ColorUtil.colorize("&e/afk &7| &e/quitafk &7- Enter or exit AFK mode"));
        if (sender.hasPermission("xshards.admin")) {
            sender.sendMessage(ColorUtil.colorize("&6Admin:"));
            sender.sendMessage(ColorUtil.colorize("&e/shards <give|remove|set> <player> <amount>"));
            sender.sendMessage(ColorUtil.colorize("&e/store <add|edit|editname|editlore|remove> ..."));
            sender.sendMessage(ColorUtil.colorize("&e/setafk &7| &e/afkremove &7| &e/xshards reload"));
        }
        sender.sendMessage(ColorUtil.colorize("&6&m================================="));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = sender.hasPermission("xshards.admin")
                    ? Arrays.asList("help", "reload", "info")
                    : Arrays.asList("help", "info");
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
