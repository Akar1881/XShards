package com.xshards.command;

import com.xshards.XShards;
import com.xshards.gui.CategoryShopMenu;
import com.xshards.gui.ShopEditorMenu;
import com.xshards.gui.ShopMenu;
import com.xshards.model.ShopCategory;
import com.xshards.util.ColorUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles /store [category|editor|restock [category]].
 */
public class StoreCommand implements TabExecutor {
    private final XShards plugin;

    public StoreCommand(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Allow console to run /store restock [category]
        if (args.length > 0 && args[0].equalsIgnoreCase("restock")) {
            if (!sender.hasPermission("xshards.admin")) {
                plugin.getMessageManager().send(sender, "command.no-permission");
                return true;
            }
            if (args.length == 1) {
                plugin.getShopManager().restockAll();
                sender.sendMessage(ColorUtil.colorize("&aRestocked all limited items across all categories!"));
            } else {
                ShopCategory cat = plugin.getShopManager().getCategory(args[1]);
                if (cat == null) {
                    sender.sendMessage(ColorUtil.colorize("&cCategory '" + args[1] + "' not found."));
                    return true;
                }
                plugin.getShopManager().restockCategory(cat.getId());
                sender.sendMessage(ColorUtil.colorize("&aRestocked all limited items in category &e" + cat.getId() + "&a!"));
            }
            return true;
        }

        if (!(sender instanceof Player)) {
            plugin.getMessageManager().send(sender, "command.only-player");
            return true;
        }
        Player player = (Player) sender;

        if (!plugin.getConfig().getBoolean("store.enabled", true) && !player.hasPermission("xshards.admin")) {
            plugin.getMessageManager().send(player, "shop.disabled");
            return true;
        }

        if (args.length == 0) {
            if (!player.hasPermission("xshards.shop")) {
                plugin.getMessageManager().send(player, "command.no-permission");
                return true;
            }
            new ShopMenu(plugin).open(player);
            return true;
        }

        String sub = args[0].toLowerCase();
        if (sub.equals("editor") || sub.equals("edit")) {
            if (!player.hasPermission("xshards.admin")) {
                plugin.getMessageManager().send(player, "command.no-permission");
                return true;
            }
            new ShopEditorMenu(plugin).open(player);
            return true;
        }

        // Open a specific category directly: /store <category>
        if (!player.hasPermission("xshards.shop")) {
            plugin.getMessageManager().send(player, "command.no-permission");
            return true;
        }
        ShopCategory cat = plugin.getShopManager().getCategory(sub);
        if (cat == null) {
            player.sendMessage(ColorUtil.colorize("&cShop category '&e" + args[0] + "&c' does not exist."));
            return true;
        }
        if (!cat.isActiveNow() && !player.hasPermission("xshards.admin")) {
            player.sendMessage(ColorUtil.colorize("&cThis shop category is not currently active!"));
            return true;
        }
        new CategoryShopMenu(plugin, cat).open(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>();
            for (ShopCategory cat : plugin.getShopManager().getCategories()) {
                if (cat.isActiveNow() || sender.hasPermission("xshards.admin")) {
                    options.add(cat.getId());
                }
            }
            if (sender.hasPermission("xshards.admin")) {
                options.add("editor");
                options.add("restock");
            }
            return options.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("restock") && sender.hasPermission("xshards.admin")) {
            return plugin.getShopManager().getCategories().stream()
                    .map(ShopCategory::getId)
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
