package com.xshards.listener;

import com.xshards.XShards;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * Handles player join registration, daily rewards, playtime shard earning,
 * and PvP kill shard rewards.
 */
public class ShardListener implements Listener {
    private final XShards plugin;
    private BukkitTask playtimeTask;

    public ShardListener(XShards plugin) {
        this.plugin = plugin;
        startPlaytimeTask();
    }

    public void startPlaytimeTask() {
        if (playtimeTask != null) {
            playtimeTask.cancel();
        }
        if (!plugin.getConfig().getBoolean("earning.playtime.enabled", true)) {
            return;
        }
        long intervalSeconds = Math.max(10, plugin.getConfig().getLong("earning.playtime.interval-seconds", 3600));
        long ticks = intervalSeconds * 20L;

        playtimeTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!plugin.getConfig().getBoolean("earning.playtime.enabled", true)) {
                return;
            }
            int amount = Math.max(1, plugin.getConfig().getInt("earning.playtime.amount", 3));
            boolean sendMsg = plugin.getConfig().getBoolean("earning.playtime.message-enabled", true);

            for (Player player : Bukkit.getOnlinePlayers()) {
                if (plugin.getAfkManager().isAfk(player.getUniqueId())) {
                    continue;
                }
                plugin.getShardManager().addShards(player, amount);
                if (sendMsg) {
                    plugin.getMessageManager().send(player, "shards.playtime-earned",
                            "{amount}", String.valueOf(amount));
                }
            }
        }, ticks, ticks);
    }

    public void shutdown() {
        if (playtimeTask != null) {
            playtimeTask.cancel();
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getShardManager().registerPlayer(player);
        plugin.getAfkManager().handleJoin(player);
        plugin.getDailyRewardManager().processLogin(player);
        plugin.getUpdateChecker().notifyAdminOnJoin(player);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("earning.kills.enabled", true)) {
            return;
        }
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }

        if (!plugin.getShardManager().canEarnKillReward(killer.getUniqueId(), victim.getUniqueId())) {
            int hours = plugin.getConfig().getInt("earning.kills.cooldown-hours", 24);
            plugin.getMessageManager().send(killer, "shards.kill-cooldown",
                    "{player}", victim.getName(),
                    "{hours}", String.valueOf(hours));
            return;
        }

        int amount = Math.max(1, plugin.getConfig().getInt("earning.kills.amount", 10));
        plugin.getShardManager().addShards(killer, amount);
        plugin.getShardManager().recordKill(killer.getUniqueId(), victim.getUniqueId());

        if (plugin.getConfig().getBoolean("earning.kills.message-enabled", true)) {
            plugin.getMessageManager().send(killer, "shards.kill-earned",
                    "{amount}", String.valueOf(amount),
                    "{player}", victim.getName());
        }
    }
}
