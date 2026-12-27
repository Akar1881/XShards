package com.xshards.command;

import com.xshards.XShards;
import com.xshards.gui.LeaderboardEditorMenu;
import com.xshards.gui.LeaderboardMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class LeaderboardCommand implements TabExecutor {
    private final XShards plugin;

    public LeaderboardCommand(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.getMessageManager().send(sender, "command.only-player");
            return true;
        }
        Player player = (Player) sender;

        if (args.length > 0 && args[0].equalsIgnoreCase("editor")) {
            if (!player.hasPermission("xshards.admin")) {
                plugin.getMessageManager().send(player, "command.no-permission");
                return true;
            }
            new LeaderboardEditorMenu(plugin).open(player);
            return true;
        }

        if (!plugin.getLeaderboardManager().isEnabled()) {
            plugin.getMessageManager().send(player, "leaderboard.disabled");
            return true;
        }
        if (!player.hasPermission("xshards.leaderboard")) {
            plugin.getMessageManager().send(player, "command.no-permission");
            return true;
        }

        int page = 1;
        if (args.length > 0) {
            try {
                page = Math.max(1, Integer.parseInt(args[0]));
            } catch (NumberFormatException ignored) {
                page = 1;
            }
        }

        new LeaderboardMenu(plugin, player, page).open(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("xshards.admin")) {
            return Collections.singletonList("editor");
        }
        return Collections.emptyList();
    }
}
