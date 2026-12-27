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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Customizable, paginated, filterable Leaderboard GUI.
 * Supports filtering by Highest Shards, Lowest Shards, Online Only, and Highest Streak.
 */
public class LeaderboardMenu extends MenuHolder {
    public enum FilterMode {
        HIGHEST_SHARDS("Highest Shards"),
        ONLINE_ONLY("Online Players Only"),
        HIGHEST_STREAK("Highest Daily Streak"),
        LOWEST_SHARDS("Lowest Shards");

        private final String label;

        FilterMode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public FilterMode next() {
            FilterMode[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public static FilterMode fromName(String raw) {
            if (raw == null) return HIGHEST_SHARDS;
            for (FilterMode m : values()) {
                if (m.name().equalsIgnoreCase(raw)) return m;
            }
            return HIGHEST_SHARDS;
        }
    }

    private final XShards plugin;
    private final Player viewer;
    private final int page;
    private final FilterMode filter;
    private final int size;
    private final int prevSlot;
    private final int filterSlot;
    private final int selfSlot;
    private final int nextSlot;

    public LeaderboardMenu(XShards plugin, Player viewer, int page) {
        this(plugin, viewer, page, FilterMode.fromName(plugin.getConfig().getString("leaderboard.default-filter", "HIGHEST_SHARDS")));
    }

    public LeaderboardMenu(XShards plugin, Player viewer, int page, FilterMode filter) {
        super(normalizeSize(plugin.getConfig().getInt("leaderboard.size", 36)),
                ColorUtil.colorize(plugin.getConfig().getString("leaderboard.title", "&6&lShards Leaderboard")
                        + " &8(#" + Math.max(1, page) + ")"));
        this.plugin = plugin;
        this.viewer = viewer;
        this.page = Math.max(1, page);
        this.filter = filter;
        this.size = inventory.getSize();
        this.prevSlot = size - 9;
        this.filterSlot = size - 6;
        this.selfSlot = size - 4;
        this.nextSlot = size - 1;
    }

    private static int normalizeSize(int raw) {
        int clamped = Math.min(54, Math.max(27, raw));
        return Math.max(27, (clamped / 9) * 9);
    }

    @Override
    public void populate() {
        inventory.clear();

        // Optional filler item (custom Base64 item, material, or NONE)
        ItemStack filler = resolveFillerItem();
        if (filler != null) {
            for (int i = size - 9; i < size; i++) {
                inventory.setItem(i, filler.clone());
            }
        }

        List<LeaderboardEntry> filtered = getFilteredEntries();
        int pageSize = size - 9;
        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / pageSize));
        int currentPage = Math.min(page, totalPages);

        int start = (currentPage - 1) * pageSize;
        int end = Math.min(start + pageSize, filtered.size());

        String nameFmt = plugin.getConfig().getString("leaderboard.entry-name", "&6#{rank} &e{player}");
        List<String> loreFmt = plugin.getConfig().getStringList("leaderboard.entry-lore");
        if (loreFmt.isEmpty()) {
            loreFmt = Arrays.asList("&7Shards: &d{shards}", "&7Streak: &e{streak} days", "&7Status: {status}");
        }

        int slot = 0;
        for (int i = start; i < end; i++) {
            LeaderboardEntry entry = filtered.get(i);
            int rank = i + 1;
            int streak = plugin.getDailyRewardManager().getStreakDays(entry.getUuid());
            boolean online = Bukkit.getPlayer(entry.getUuid()) != null;
            String status = online ? "&aOnline" : "&7Offline";

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(Bukkit.getOfflinePlayer(entry.getUuid()));
                meta.setDisplayName(ColorUtil.colorize(nameFmt
                        .replace("{rank}", String.valueOf(rank))
                        .replace("{player}", entry.getPlayerName())));
                List<String> lore = new ArrayList<>();
                for (String line : loreFmt) {
                    lore.add(ColorUtil.colorize(line
                            .replace("{rank}", String.valueOf(rank))
                            .replace("{player}", entry.getPlayerName())
                            .replace("{shards}", ColorUtil.formatNumber(entry.getShards()))
                            .replace("{streak}", String.valueOf(streak))
                            .replace("{status}", status)));
                }
                meta.setLore(lore);
                head.setItemMeta(meta);
            }
            inventory.setItem(slot++, head);
        }

        // Control Bar Buttons
        if (currentPage > 1) {
            inventory.setItem(prevSlot, button(Material.ARROW, "&e« Previous Page"));
        }
        if (currentPage < totalPages) {
            inventory.setItem(nextSlot, button(Material.ARROW, "&eNext Page »"));
        }

        inventory.setItem(filterSlot, button(Material.HOPPER, "&b&lFilter: &f" + filter.getLabel(),
                "&7Click to cycle filter:",
                (filter == FilterMode.HIGHEST_SHARDS ? "&a▸ " : "&7  ") + "Highest Shards",
                (filter == FilterMode.ONLINE_ONLY ? "&a▸ " : "&7  ") + "Online Players Only",
                (filter == FilterMode.HIGHEST_STREAK ? "&a▸ " : "&7  ") + "Highest Daily Streak",
                (filter == FilterMode.LOWEST_SHARDS ? "&a▸ " : "&7  ") + "Lowest Shards"));

        if (viewer != null) {
            int myRank = plugin.getLeaderboardManager().getPlayerRank(viewer.getUniqueId());
            int myShards = plugin.getShardManager().getShards(viewer);
            int myStreak = plugin.getDailyRewardManager().getStreakDays(viewer.getUniqueId());
            ItemStack self = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta sm = (SkullMeta) self.getItemMeta();
            if (sm != null) {
                sm.setOwningPlayer(viewer);
                sm.setDisplayName(ColorUtil.colorize("&6&lYour Stats"));
                sm.setLore(ColorUtil.colorize(Arrays.asList(
                        "&7Rank: &e" + (myRank > 0 ? "#" + myRank : "Unranked"),
                        "&7Shards: &d" + ColorUtil.formatNumber(myShards),
                        "&7Streak: &e" + myStreak + " days"
                )));
                self.setItemMeta(sm);
            }
            inventory.setItem(selfSlot, self);
        }
    }

    private ItemStack resolveFillerItem() {
        String base64 = plugin.getConfig().getString("leaderboard.filler-base64", "");
        if (base64 != null && !base64.isEmpty()) {
            try {
                ItemStack custom = com.xshards.util.ItemSerializer.deserialize(java.util.Base64.getDecoder().decode(base64));
                if (custom != null && custom.getType() != Material.AIR) {
                    return custom;
                }
            } catch (Exception ignored) {
            }
        }
        String fillerName = plugin.getConfig().getString("leaderboard.filler-material", "GRAY_STAINED_GLASS_PANE");
        if (fillerName == null || fillerName.equalsIgnoreCase("NONE")) {
            return null;
        }
        Material mat = Material.matchMaterial(fillerName);
        if (mat == null || mat == Material.AIR) {
            return null;
        }
        ItemStack filler = new ItemStack(mat);
        ItemMeta fm = filler.getItemMeta();
        if (fm != null) {
            fm.setDisplayName(" ");
            filler.setItemMeta(fm);
        }
        return filler;
    }

    private List<LeaderboardEntry> getFilteredEntries() {
        List<LeaderboardEntry> base = new ArrayList<>(plugin.getLeaderboardManager().getEntries());
        switch (filter) {
            case ONLINE_ONLY:
                return base.stream()
                        .filter(e -> Bukkit.getPlayer(e.getUuid()) != null)
                        .collect(Collectors.toList());
            case HIGHEST_STREAK:
                base.sort(Comparator.comparingInt((LeaderboardEntry e) ->
                        plugin.getDailyRewardManager().getStreakDays(e.getUuid())).reversed());
                return base;
            case LOWEST_SHARDS:
                base.sort(Comparator.comparingInt(LeaderboardEntry::getShards));
                return base;
            case HIGHEST_SHARDS:
            default:
                return base;
        }
    }

    private ItemStack button(Material mat, String name, String... lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
            if (lore.length > 0) {
                meta.setLore(ColorUtil.colorize(Arrays.asList(lore)));
            }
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
        if (slot == prevSlot && page > 1) {
            new LeaderboardMenu(plugin, player, page - 1, filter).open(player);
        } else if (slot == nextSlot) {
            new LeaderboardMenu(plugin, player, page + 1, filter).open(player);
        } else if (slot == filterSlot) {
            new LeaderboardMenu(plugin, player, 1, filter.next()).open(player);
        }
    }
}
