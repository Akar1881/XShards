package com.xshards.manager;

import com.xshards.XShards;
import com.xshards.model.LeaderboardEntry;
import com.xshards.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Periodically refreshes and caches the shard leaderboard asynchronously so
 * PlaceholderAPI holograms and /leaderboard never block the main server thread.
 */
public class LeaderboardManager {
    private final XShards plugin;
    private final DatabaseManager db;
    private volatile List<LeaderboardEntry> cachedEntries = Collections.emptyList();
    private BukkitTask refreshTask;

    public LeaderboardManager(XShards plugin, DatabaseManager db) {
        this.plugin = plugin;
        this.db = db;
        startRefreshTask();
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("leaderboard.enabled", true);
    }

    public void startRefreshTask() {
        if (refreshTask != null) {
            refreshTask.cancel();
        }
        long intervalTicks = Math.max(5, plugin.getConfig().getInt("leaderboard.cache-refresh-seconds", 30)) * 20L;
        refreshTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::refreshNow, 20L, intervalTicks);
    }

    public void refreshNow() {
        List<LeaderboardEntry> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT uuid, player_name, shards FROM player_shards ORDER BY shards DESC LIMIT 100");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    list.add(new LeaderboardEntry(uuid, rs.getString("player_name"), rs.getInt("shards")));
                } catch (IllegalArgumentException ignored) {
                }
            }
            this.cachedEntries = Collections.unmodifiableList(list);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to refresh leaderboard cache", e);
        }
    }

    public List<LeaderboardEntry> getEntries() {
        return cachedEntries;
    }

    public String getPlayerAtRank(int rank) {
        List<LeaderboardEntry> entries = cachedEntries;
        if (rank < 1 || rank > entries.size()) {
            return "None";
        }
        return entries.get(rank - 1).getPlayerName();
    }

    public int getShardsAtRank(int rank) {
        List<LeaderboardEntry> entries = cachedEntries;
        if (rank < 1 || rank > entries.size()) {
            return 0;
        }
        return entries.get(rank - 1).getShards();
    }

    public int getPlayerRank(UUID uuid) {
        List<LeaderboardEntry> entries = cachedEntries;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).getUuid().equals(uuid)) {
                return i + 1;
            }
        }
        return 0;
    }

    public void shutdown() {
        if (refreshTask != null) {
            refreshTask.cancel();
        }
    }
}
