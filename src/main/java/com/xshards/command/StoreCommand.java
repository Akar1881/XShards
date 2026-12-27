package com.xshards.command;

import com.xshards.XShards;
import com.xshards.gui.ShopMenu;
import com.xshards.manager.ShopManager;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class StoreCommand implements TabExecutor {
    private final XShards plugin;

    public StoreCommand(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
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

        if (!player.hasPermission("xshards.admin")) {
            plugin.getMessageManager().send(player, "command.no-permission");
            return true;
        }

        String sub = args[0].toLowerCase();
        ShopManager shop = plugin.getShopManager();
        int maxSlot = shop.getShopSize() - 1;

        switch (sub) {
            case "add": {
                if (args.length < 3) {
                    plugin.getMessageManager().send(player, "shop.usage");
                    return true;
                }
                int slot = parseSlot(player, args[1], maxSlot);
                if (slot < 0) return true;
                double price = parsePrice(player, args[2]);
                if (price < 0) return true;

                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand == null || hand.getType() == Material.AIR) {
                    plugin.getMessageManager().send(player, "shop.add-no-item");
                    return true;
                }
                shop.addItem(slot, hand, price);
                plugin.getMessageManager().send(player, "shop.add-success",
                        "{slot}", String.valueOf(slot),
                        "{price}", ShopManager.formatPrice(price));
                return true;
            }
            case "edit": {
                if (args.length < 3) {
                    plugin.getMessageManager().send(player, "shop.usage");
                    return true;
                }
                int slot = parseSlot(player, args[1], maxSlot);
                if (slot < 0) return true;
                double price = parsePrice(player, args[2]);
                if (price < 0) return true;

                if (!shop.editPrice(slot, price)) {
                    plugin.getMessageManager().send(player, "shop.no-item-in-slot", "{slot}", String.valueOf(slot));
                    return true;
                }
                plugin.getMessageManager().send(player, "shop.edit-success",
                        "{slot}", String.valueOf(slot),
                        "{price}", ShopManager.formatPrice(price));
                return true;
            }
            case "editname": {
                if (args.length < 3) {
                    plugin.getMessageManager().send(player, "shop.usage");
                    return true;
                }
                int slot = parseSlot(player, args[1], maxSlot);
                if (slot < 0) return true;
                String name = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                if (!shop.setDisplayName(slot, name)) {
                    plugin.getMessageManager().send(player, "shop.no-item-in-slot", "{slot}", String.valueOf(slot));
                    return true;
                }
                plugin.getMessageManager().send(player, "shop.editname-success", "{slot}", String.valueOf(slot));
                return true;
            }
            case "editlore": {
                if (args.length < 3) {
                    plugin.getMessageManager().send(player, "shop.usage");
                    return true;
                }
                int slot = parseSlot(player, args[1], maxSlot);
                if (slot < 0) return true;
                String raw = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                List<String> lore = Arrays.asList(raw.split("\\|"));
                if (!shop.setLore(slot, lore)) {
                    plugin.getMessageManager().send(player, "shop.no-item-in-slot", "{slot}", String.valueOf(slot));
                    return true;
                }
                plugin.getMessageManager().send(player, "shop.editlore-success", "{slot}", String.valueOf(slot));
                return true;
            }
            case "remove": {
                if (args.length < 2) {
                    plugin.getMessageManager().send(player, "shop.usage");
                    return true;
                }
                int slot = parseSlot(player, args[1], maxSlot);
                if (slot < 0) return true;
                if (!shop.removeItem(slot)) {
                    plugin.getMessageManager().send(player, "shop.no-item-in-slot", "{slot}", String.valueOf(slot));
                    return true;
                }
                plugin.getMessageManager().send(player, "shop.remove-success", "{slot}", String.valueOf(slot));
                return true;
            }
            default:
                plugin.getMessageManager().send(player, "shop.usage");
                return true;
        }
    }

    private int parseSlot(Player player, String raw, int maxSlot) {
        try {
            int slot = Integer.parseInt(raw);
            if (slot < 0 || slot > maxSlot) {
                plugin.getMessageManager().send(player, "shop.invalid-slot", "{max}", String.valueOf(maxSlot));
                return -1;
            }
            return slot;
        } catch (NumberFormatException e) {
            plugin.getMessageManager().send(player, "command.invalid-number");
            return -1;
        }
    }

    private double parsePrice(Player player, String raw) {
        try {
            double price = Double.parseDouble(raw);
            if (price <= 0) {
                plugin.getMessageManager().send(player, "command.invalid-number");
                return -1;
            }
            return price;
        } catch (NumberFormatException e) {
            plugin.getMessageManager().send(player, "command.invalid-number");
            return -1;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("xshards.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return Arrays.asList("add", "edit", "editname", "editlore", "remove").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
