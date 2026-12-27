package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import com.xshards.util.ItemSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.Base64;

/**
 * In-game visual editor for the Leaderboard GUI (/leaderboard editor).
 * Supports custom filler item (NONE / Default Glass / Custom Item from hand or cursor).
 */
public class LeaderboardEditorMenu extends MenuHolder {
    private final XShards plugin;

    public LeaderboardEditorMenu(XShards plugin) {
        super(27, ColorUtil.colorize("&b&lLeaderboard Editor"));
        this.plugin = plugin;
    }

    @Override
    public void populate() {
        inventory.clear();
        int size = plugin.getConfig().getInt("leaderboard.size", 36);
        String title = plugin.getConfig().getString("leaderboard.title", "&6&lShards Leaderboard");
        String defaultFilter = plugin.getConfig().getString("leaderboard.default-filter", "HIGHEST_SHARDS");
        String fillerBase64 = plugin.getConfig().getString("leaderboard.filler-base64", "");
        String fillerLabel = (fillerBase64 != null && !fillerBase64.isEmpty())
                ? "Custom Item"
                : plugin.getConfig().getString("leaderboard.filler-material", "GRAY_STAINED_GLASS_PANE");

        inventory.setItem(10, button(Material.CHEST, "&eCycle GUI Size (27-54)",
                "&7Current: &f" + size + " slots"));
        inventory.setItem(12, button(Material.NAME_TAG, "&eEdit GUI Title",
                "&7Current: " + title));
        inventory.setItem(14, button(Material.HOPPER, "&eCycle Default Filter",
                "&7Current: &f" + defaultFilter));
        inventory.setItem(16, button(Material.GRAY_STAINED_GLASS_PANE, "&eBottom Bar Filler",
                "&7Current: &f" + fillerLabel,
                "",
                "&aLeft-Click (with item in hand): &7Set Custom Filler",
                "&bRight-Click: &7Toggle NONE / Default Glass"));
        inventory.setItem(22, button(Material.EMERALD, "&aPreview Leaderboard",
                "&7Click to open the leaderboard"));
    }

    private ItemStack button(Material mat, String name, String... lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
            meta.setLore(ColorUtil.colorize(Arrays.asList(lore)));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        Runnable reopen = () -> new LeaderboardEditorMenu(plugin).open(player);

        switch (slot) {
            case 10: {
                int current = plugin.getConfig().getInt("leaderboard.size", 36);
                int next = current >= 54 ? 27 : current + 9;
                plugin.getConfig().set("leaderboard.size", next);
                plugin.saveConfig();
                populate();
                break;
            }
            case 12:
                plugin.getChatPromptManager().prompt(player, "Enter new leaderboard GUI title:", input -> {
                    plugin.getConfig().set("leaderboard.title", input);
                    plugin.saveConfig();
                    reopen.run();
                }, reopen);
                break;
            case 14: {
                LeaderboardMenu.FilterMode cur = LeaderboardMenu.FilterMode.fromName(
                        plugin.getConfig().getString("leaderboard.default-filter", "HIGHEST_SHARDS"));
                plugin.getConfig().set("leaderboard.default-filter", cur.next().name());
                plugin.saveConfig();
                populate();
                break;
            }
            case 16: {
                if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
                    plugin.getConfig().set("leaderboard.filler-base64", "");
                    String cur = plugin.getConfig().getString("leaderboard.filler-material", "GRAY_STAINED_GLASS_PANE");
                    String next = cur.equalsIgnoreCase("NONE") ? "GRAY_STAINED_GLASS_PANE" : "NONE";
                    plugin.getConfig().set("leaderboard.filler-material", next);
                    plugin.saveConfig();
                    populate();
                } else {
                    ItemStack hand = player.getInventory().getItemInMainHand();
                    if (hand != null && hand.getType() != Material.AIR) {
                        String encoded = Base64.getEncoder().encodeToString(ItemSerializer.serialize(hand.clone()));
                        plugin.getConfig().set("leaderboard.filler-base64", encoded);
                        plugin.getConfig().set("leaderboard.filler-material", hand.getType().name());
                        plugin.saveConfig();
                        player.sendMessage(ColorUtil.colorize("&aSet custom leaderboard filler item to &e" + hand.getType().name() + "&a!"));
                        populate();
                    } else {
                        player.sendMessage(ColorUtil.colorize("&eHold a custom item in your hand and Left-Click, or Right-Click to toggle NONE/Glass!"));
                    }
                }
                break;
            }
            case 22:
                new LeaderboardMenu(plugin, player, 1).open(player);
                break;
            default:
                break;
        }
    }

    @Override
    public void handleBottomClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (clicked != null && clicked.getType() != Material.AIR) {
            String encoded = Base64.getEncoder().encodeToString(ItemSerializer.serialize(clicked.clone()));
            plugin.getConfig().set("leaderboard.filler-base64", encoded);
            plugin.getConfig().set("leaderboard.filler-material", clicked.getType().name());
            plugin.saveConfig();
            event.getWhoClicked().sendMessage(ColorUtil.colorize("&aSet custom leaderboard filler item to &e" + clicked.getType().name() + "&a!"));
            populate();
        }
    }
}
