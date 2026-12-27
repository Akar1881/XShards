package com.xshards.manager;

import com.xshards.XShards;
import com.xshards.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Manages player shard balances with an in-memory thread-safe cache
 * backed by asynchronous SQLite/MySQL persistence.
 */
public class ShardManager {
    private final XShards plugin;
    private final DatabaseManager db;
    private final Map<UUID, Integer> balances = new ConcurrentHashMap<>();
    private final Map<UUID, String> names = new ConcurrentHashMap<>();
    private final Map<UUID, Map<UUID, Long>> killCooldowns = new ConcurrentHashMap<>();

    public ShardManager(XShards plugin, DatabaseManager db) {
        this.plugin = plugin;
        this.db = db;
        loadAll();
    }

    public void loadAll() {
        balances.clear();
        names.clear();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT uuid, player_name, shards FROM player_shards");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    balances.put(uuid, Math.max(0, rs.getInt("shards")));
                    names.put(uuid, rs.getString("player_name"));
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load player shard balances", e);
        }
    }

    public void saveAllSync() {
        String sql = db.isMySQL()
                ? "INSERT INTO player_shards (uuid, player_name, shards) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE player_name = VALUES(player_name), shards = VALUES(shards)"
                : "INSERT OR REPLACE INTO player_shards (uuid, player_name, shards) VALUES (?, ?, ?)";
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Map.Entry<UUID, Integer> entry : balances.entrySet()) {
                    UUID uuid = entry.getKey();
                    ps.setString(1, uuid.toString());
                    ps.setString(2, resolveName(uuid));
                    ps.setInt(3, entry.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save all shard balances", e);
        }
    }

    private void savePlayerAsync(UUID uuid, String playerName, int shards) {
        Runnable task = () -> {
            String sql = db.isMySQL()
                    ? "INSERT INTO player_shards (uuid, player_name, shards) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE player_name = VALUES(player_name), shards = VALUES(shards)"
                    : "INSERT OR REPLACE INTO player_shards (uuid, player_name, shards) VALUES (?, ?, ?)";
            try (Connection conn = db.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, playerName);
                ps.setInt(3, shards);
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save shard balance for " + playerName, e);
            }
        };

        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
    }

    public void registerPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        names.put(uuid, player.getName());
        balances.putIfAbsent(uuid, 0);
        savePlayerAsync(uuid, player.getName(), balances.get(uuid));
    }

    public int getShards(UUID uuid) {
        return balances.getOrDefault(uuid, 0);
    }

    public int getShards(OfflinePlayer player) {
        return getShards(player.getUniqueId());
    }

    public void setShards(OfflinePlayer player, int amount) {
        int clamped = Math.max(0, amount);
        UUID uuid = player.getUniqueId();
        String name = player.getName() != null ? player.getName() : resolveName(uuid);
        names.put(uuid, name);
        balances.put(uuid, clamped);
        savePlayerAsync(uuid, name, clamped);
    }

    public void addShards(OfflinePlayer player, int amount) {
        if (amount == 0) {
            return;
        }
        int current = getShards(player);
        long updated = (long) current + amount;
        int clamped = (int) Math.max(0, Math.min(Integer.MAX_VALUE, updated));
        setShards(player, clamped);
    }

    public boolean removeShards(OfflinePlayer player, int amount) {
        if (amount <= 0) {
            return false;
        }
        int current = getShards(player);
        if (current < amount) {
            return false;
        }
        setShards(player, current - amount);
        return true;
    }

    public boolean canEarnKillReward(UUID killer, UUID victim) {
        int hours = plugin.getConfig().getInt("earning.kills.cooldown-hours", 24);
        if (hours <= 0) {
            return true;
        }
        long cooldownMs = hours * 3600L * 1000L;
        Map<UUID, Long> killerMap = killCooldowns.get(killer);
        if (killerMap == null) {
            return true;
        }
        Long lastKill = killerMap.get(victim);
        return lastKill == null || (System.currentTimeMillis() - lastKill) >= cooldownMs;
    }

    public void recordKill(UUID killer, UUID victim) {
        killCooldowns.computeIfAbsent(killer, k -> new ConcurrentHashMap<>())
                .put(victim, System.currentTimeMillis());
    }

    private String resolveName(UUID uuid) {
        String cached = names.get(uuid);
        if (cached != null && !cached.isEmpty()) {
            return cached;
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        return offline.getName() != null ? offline.getName() : "Unknown";
    }
}
