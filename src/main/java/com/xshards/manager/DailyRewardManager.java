package com.xshards.manager;

import com.xshards.XShards;
import com.xshards.config.MessageManager;
import com.xshards.model.StreakData;
import com.xshards.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Handles daily login shard rewards and configurable streak multipliers.
 */
public class DailyRewardManager {
    private final XShards plugin;
    private final DatabaseManager db;
    private final ShardManager shardManager;
    private final MessageManager messages;
    private final Map<UUID, StreakData> cache = new ConcurrentHashMap<>();

    public DailyRewardManager(XShards plugin, DatabaseManager db, ShardManager shardManager, MessageManager messages) {
        this.plugin = plugin;
        this.db = db;
        this.shardManager = shardManager;
        this.messages = messages;
    }

    public int getStreakDays(UUID uuid) {
        StreakData data = cache.get(uuid);
        return data == null ? 0 : data.getStreakDays();
    }

    public void processLogin(Player player) {
        if (!plugin.getConfig().getBoolean("daily-rewards.enabled", true)) {
            return;
        }
        UUID uuid = player.getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            StreakData data = loadStreak(uuid);
            LocalDate today = LocalDate.now();
            LocalDate last = data.getLastLoginDate();

            if (last != null && last.equals(today)) {
                return;
            }

            boolean streakReset = false;
            String activeStage = plugin.getConfig().getString("daily-rewards.streak.active-stage", "easy").toLowerCase();

            if (last != null) {
                long daysBetween = ChronoUnit.DAYS.between(last, today);
                if (daysBetween > 1) {
                    data.setStreakDays(1);
                    data.setMultiplier(1.0);
                    data.setStage(activeStage);
                    streakReset = true;
                } else if (daysBetween == 1) {
                    data.setStreakDays(data.getStreakDays() + 1);
                    data.setStage(activeStage);
                    updateMultiplier(data, activeStage);
                }
            } else {
                data.setStreakDays(1);
                data.setMultiplier(1.0);
                data.setStage(activeStage);
            }

            data.setLastLoginDate(today);
            saveStreak(uuid, data);
            cache.put(uuid, data);

            int base = plugin.getConfig().getInt("daily-rewards.amount", 10);
            int reward = Math.max(1, (int) Math.round(base * data.getMultiplier()));
            boolean finalReset = streakReset;

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) {
                    return;
                }
                shardManager.addShards(player, reward);
                if (finalReset) {
                    messages.send(player, "daily-reward.streak-reset");
                }
                messages.send(player, "daily-reward.received", "{amount}", String.valueOf(reward));
                if (plugin.getConfig().getBoolean("daily-rewards.streak.enabled", true)) {
                    messages.send(player, "daily-reward.streak-active",
                            "{days}", String.valueOf(data.getStreakDays()),
                            "{multiplier}", String.format("%.1f", data.getMultiplier()),
                            "{stage}", data.getStage());
                }
            });
        });
    }

    private void updateMultiplier(StreakData data, String stage) {
        if (!plugin.getConfig().getBoolean("daily-rewards.streak.enabled", true)) {
            return;
        }
        double increment = plugin.getConfig().getDouble("daily-rewards.streak.increment", 0.1);
        double maxMultiplier = plugin.getConfig().getDouble("daily-rewards.streak.max-multiplier", 5.0);
        int interval = Math.max(1, plugin.getConfig().getInt("daily-rewards.streak.stages." + stage + ".interval", 1));

        if (data.getStreakDays() % interval == 0) {
            double next = data.getMultiplier() + increment;
            if (maxMultiplier > 0 && next > maxMultiplier) {
                next = maxMultiplier;
            }
            data.setMultiplier(Math.round(next * 100.0) / 100.0);
        }
    }

    private StreakData loadStreak(UUID uuid) {
        StreakData cached = cache.get(uuid);
        if (cached != null) {
            return cached;
        }
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT last_reward_date, streak_days, multiplier, stage FROM daily_rewards WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String dateStr = rs.getString("last_reward_date");
                    LocalDate date = (dateStr != null && !dateStr.isEmpty()) ? LocalDate.parse(dateStr) : null;
                    StreakData data = new StreakData(
                            date,
                            rs.getInt("streak_days"),
                            rs.getDouble("multiplier"),
                            rs.getString("stage")
                    );
                    cache.put(uuid, data);
                    return data;
                }
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to load daily reward streak for " + uuid, e);
        }
        return new StreakData(null, 0, 1.0, "easy");
    }

    private void saveStreak(UUID uuid, StreakData data) {
        String sql = db.isMySQL()
                ? "INSERT INTO daily_rewards (uuid, last_reward_date, streak_days, multiplier, stage) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE last_reward_date=VALUES(last_reward_date), streak_days=VALUES(streak_days), multiplier=VALUES(multiplier), stage=VALUES(stage)"
                : "INSERT OR REPLACE INTO daily_rewards (uuid, last_reward_date, streak_days, multiplier, stage) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, data.getLastLoginDate() != null ? data.getLastLoginDate().toString() : null);
            ps.setInt(3, data.getStreakDays());
            ps.setDouble(4, data.getMultiplier());
            ps.setString(5, data.getStage());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save daily reward streak for " + uuid, e);
        }
    }
}
