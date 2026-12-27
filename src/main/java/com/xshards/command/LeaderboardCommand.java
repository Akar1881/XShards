package com.xshards.command;

import com.xshards.XShards;
import com.xshards.gui.LeaderboardMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LeaderboardCommand implements CommandExecutor {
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

        new LeaderboardMenu(plugin, page).open(player);
        return true;
    }
}
