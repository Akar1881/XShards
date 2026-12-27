package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.model.LeaderboardEntry;
import com.xshards.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Arrays;
import java.util.List;

public class LeaderboardMenu extends MenuHolder {
    private static final int PAGE_SIZE = 7;
    private static final int PREV_SLOT = 18;
    private static final int NEXT_SLOT = 26;

    private final XShards plugin;
    private final int page;

    public LeaderboardMenu(XShards plugin, int page) {
        super(27, ColorUtil.colorize(
                plugin.getConfig().getString("leaderboard.title", "&6&lShards Leaderboard")
                        + " &8(#" + Math.max(1, page) + ")"));
        this.plugin = plugin;
        this.page = Math.max(1, page);
    }

    @Override
    public void populate() {
        inventory.clear();
        List<LeaderboardEntry> entries = plugin.getLeaderboardManager().getEntries();
        int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / PAGE_SIZE));
        int currentPage = Math.min(page, totalPages);

        int start = (currentPage - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, entries.size());

        int slot = 10;
        for (int i = start; i < end; i++) {
            LeaderboardEntry entry = entries.get(i);
            int rank = i + 1;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(Bukkit.getOfflinePlayer(entry.getUuid()));
                meta.setDisplayName(ColorUtil.colorize("&6#" + rank + " &e" + entry.getPlayerName()));
                meta.setLore(Arrays.asList(
                        ColorUtil.colorize("&7Shards: &d" + ColorUtil.formatNumber(entry.getShards()))
                ));
                head.setItemMeta(meta);
            }
            inventory.setItem(slot++, head);
        }

        if (currentPage > 1) {
            inventory.setItem(PREV_SLOT, navButton("&e« Previous Page"));
        }
        if (currentPage < totalPages) {
            inventory.setItem(NEXT_SLOT, navButton("&eNext Page »"));
        }
    }

    private ItemStack navButton(String name) {
        ItemStack arrow = new ItemStack(Material.ARROW);
        ItemMeta meta = arrow.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
            arrow.setItemMeta(meta);
        }
        return arrow;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        if (slot == PREV_SLOT && event.getCurrentItem() != null) {
            new LeaderboardMenu(plugin, page - 1).open(player);
        } else if (slot == NEXT_SLOT && event.getCurrentItem() != null) {
            new LeaderboardMenu(plugin, page + 1).open(player);
        }
    }
}
