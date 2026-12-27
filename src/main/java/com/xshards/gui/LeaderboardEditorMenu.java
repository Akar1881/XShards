package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/**
 * In-game visual editor for the Leaderboard GUI (/leaderboard editor).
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
        String filler = plugin.getConfig().getString("leaderboard.filler-material", "GRAY_STAINED_GLASS_PANE");

        inventory.setItem(10, button(Material.CHEST, "&eCycle GUI Size (27-54)",
                "&7Current: &f" + size + " slots"));
        inventory.setItem(12, button(Material.NAME_TAG, "&eEdit GUI Title",
                "&7Current: " + title));
        inventory.setItem(14, button(Material.HOPPER, "&eCycle Default Filter",
                "&7Current: &f" + defaultFilter));
        inventory.setItem(16, button(Material.GRAY_STAINED_GLASS_PANE, "&eToggle Bottom Bar Filler",
                "&7Current: &f" + filler));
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
                    new LeaderboardEditorMenu(plugin).open(player);
                });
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
                String cur = plugin.getConfig().getString("leaderboard.filler-material", "GRAY_STAINED_GLASS_PANE");
                String next = cur.equalsIgnoreCase("NONE") ? "GRAY_STAINED_GLASS_PANE" : "NONE";
                plugin.getConfig().set("leaderboard.filler-material", next);
                plugin.saveConfig();
                populate();
                break;
            }
            case 22:
                new LeaderboardMenu(plugin, player, 1).open(player);
                break;
            default:
                break;
        }
    }
}
