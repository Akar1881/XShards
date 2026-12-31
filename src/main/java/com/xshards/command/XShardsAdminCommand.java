package com.xshards.command;

import com.xshards.XShards;
import com.xshards.gui.ShopEditorMenu;
import com.xshards.util.ColorUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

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
        switch (sub) {
            case "reload":
                if (!sender.hasPermission("xshards.admin")) {
                    plugin.getMessageManager().send(sender, "command.no-permission");
                    return true;
                }
                plugin.reloadPlugin();
                plugin.getMessageManager().send(sender, "xshards.reloaded");
                return true;

            case "info":
                sender.sendMessage(ColorUtil.colorize("&6XShards &fv" + plugin.getDescription().getVersion()
                        + " &7| Storage: &e" + plugin.getDatabaseManager().getStorageType().toUpperCase()
                        + " &7| Categories: &e" + plugin.getShopManager().getCategories().size()));
                return true;

            case "changelog":
                if (!sender.hasPermission("xshards.admin")) {
                    plugin.getMessageManager().send(sender, "command.no-permission");
                    return true;
                }
                plugin.getUpdateChecker().sendChangelog(sender);
                return true;

            case "shopeditor":
            case "editor":
                if (!(sender instanceof Player)) {
                    plugin.getMessageManager().send(sender, "command.only-player");
                    return true;
                }
                if (!sender.hasPermission("xshards.admin")) {
                    plugin.getMessageManager().send(sender, "command.no-permission");
                    return true;
                }
                new ShopEditorMenu(plugin).open((Player) sender);
                return true;

            case "place":
                if (!(sender instanceof Player)) {
                    plugin.getMessageManager().send(sender, "command.only-player");
                    return true;
                }
                if (!sender.hasPermission("xshards.admin")) {
                    plugin.getMessageManager().send(sender, "command.no-permission");
                    return true;
                }
                Player player = (Player) sender;
                if (args.length < 2) {
                    player.sendMessage(ColorUtil.colorize("&cUsage: /xshards place <afkpalace|undo>"));
                    return true;
                }
                if (args[1].equalsIgnoreCase("afkpalace")) {
                    plugin.getAfkPalaceBuilder().placeInFrontOf(player);
                } else if (args[1].equalsIgnoreCase("undo")) {
                    com.xshards.gui.ActionConfirmMenu.request(plugin, player, "delete", "&cConfirm Undo Citadel",
                            "Remove the placed Dark Fantasy AFK Citadel", () -> {
                                player.closeInventory();
                                if (!plugin.getAfkPalaceBuilder().undo(player)) {
                                    player.sendMessage(ColorUtil.colorize("&cNothing to undo."));
                                }
                            }, player::closeInventory);
                } else {
                    player.sendMessage(ColorUtil.colorize("&cUsage: /xshards place <afkpalace|undo>"));
                }
                return true;

            default:
                plugin.getMessageManager().send(sender, "xshards.unknown-command");
                return true;
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ColorUtil.colorize("&6&m=========&r &6&lXShards Help &6&m========="));
        sender.sendMessage(ColorUtil.colorize("&e/shards &7- Check your shard balance"));
        sender.sendMessage(ColorUtil.colorize("&e/store [category] &7- Open the Shard Shop"));
        sender.sendMessage(ColorUtil.colorize("&e/transfer <player> <amount> &7- Send shards (/shardspay)"));
        sender.sendMessage(ColorUtil.colorize("&e/leaderboard [page] &7- View top shard holders"));
        sender.sendMessage(ColorUtil.colorize("&e/afk &7| &e/quitafk &7- Enter or exit AFK mode"));
        if (sender.hasPermission("xshards.admin")) {
            sender.sendMessage(ColorUtil.colorize("&6Admin:"));
            sender.sendMessage(ColorUtil.colorize("&e/store editor &7- Open visual Shop Editor GUI"));
            sender.sendMessage(ColorUtil.colorize("&e/store restock [category] &7- Reset limited item stocks"));
            sender.sendMessage(ColorUtil.colorize("&e/shards <give|remove|set> <player> <amount>"));
            sender.sendMessage(ColorUtil.colorize("&e/xshards place afkpalace &7- Spawn Grand AFK Palace Mansion"));
            sender.sendMessage(ColorUtil.colorize("&e/setafk &7| &e/afkremove &7| &e/xshards reload"));
        }
        sender.sendMessage(ColorUtil.colorize("&6&m================================="));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = sender.hasPermission("xshards.admin")
                    ? Arrays.asList("help", "info", "reload", "changelog", "shopeditor", "place")
                    : Arrays.asList("help", "info");
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("place") && sender.hasPermission("xshards.admin")) {
            return Arrays.asList("afkpalace", "undo").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
