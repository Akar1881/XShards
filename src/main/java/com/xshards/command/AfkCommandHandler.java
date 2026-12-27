package com.xshards.command;

import com.xshards.XShards;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Handles /afk, /quitafk, /setafk, and /afkremove.
 */
public class AfkCommandHandler implements CommandExecutor {
    private final XShards plugin;

    public AfkCommandHandler(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.getMessageManager().send(sender, "command.only-player");
            return true;
        }
        Player player = (Player) sender;
        String cmd = command.getName().toLowerCase();

        switch (cmd) {
            case "afk":
                if (!player.hasPermission("xshards.use")) {
                    plugin.getMessageManager().send(player, "command.no-permission");
                    return true;
                }
                plugin.getAfkManager().startAfkTeleport(player);
                return true;

            case "quitafk":
                plugin.getAfkManager().exitAfk(player, false);
                return true;

            case "imstuck":
                if (!plugin.getAfkManager().isAfk(player.getUniqueId())) {
                    plugin.getMessageManager().send(player, "afk.not-in-afk");
                    return true;
                }
                org.bukkit.Location afkLoc = plugin.getAfkManager().getAfkLocation();
                if (afkLoc != null && afkLoc.getWorld() != null) {
                    player.teleport(afkLoc);
                    player.sendMessage(com.xshards.util.ColorUtil.colorize("&aTeleported you back to the AFK landing spot!"));
                } else {
                    plugin.getMessageManager().send(player, "afk.no-location");
                }
                return true;

            case "setafk":
                if (!player.hasPermission("xshards.admin")) {
                    plugin.getMessageManager().send(player, "command.no-permission");
                    return true;
                }
                World.Environment env = player.getWorld().getEnvironment();
                if (plugin.getConfig().getBoolean("earning.afk.block-nether-end", true)
                        && (env == World.Environment.NETHER || env == World.Environment.THE_END)) {
                    plugin.getMessageManager().send(player, "afk.invalid-world");
                    return true;
                }
                plugin.getAfkManager().setAfkLocation(player.getLocation());
                plugin.getMessageManager().send(player, "afk.location-set");
                return true;

            case "afkremove":
                if (!player.hasPermission("xshards.admin")) {
                    plugin.getMessageManager().send(player, "command.no-permission");
                    return true;
                }
                com.xshards.gui.ActionConfirmMenu.request(plugin, player, "delete", "&cConfirm Remove AFK",
                        "Remove the server AFK location", () -> {
                            plugin.getAfkManager().removeAfkLocation();
                            plugin.getMessageManager().send(player, "afk.location-removed");
                            player.closeInventory();
                        }, player::closeInventory);
                return true;

            default:
                return false;
        }
    }
}
