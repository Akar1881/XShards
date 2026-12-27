package com.xshards.api;

import com.xshards.XShards;
import org.bukkit.OfflinePlayer;

import java.util.UUID;

/**
 * Public API for third-party plugins (e.g., cosmetics, crates, quests) to
 * query and modify player shard balances safely.
 */
public final class XShardsAPI {
    private static XShards instance;

    private XShardsAPI() {
    }

    public static void init(XShards plugin) {
        instance = plugin;
    }

    public static void shutdown() {
        instance = null;
    }

    public static boolean isAvailable() {
        return instance != null && instance.isEnabled();
    }

    public static int getShards(UUID uuid) {
        ensureInit();
        return instance.getShardManager().getShards(uuid);
    }

    public static int getShards(OfflinePlayer player) {
        ensureInit();
        return instance.getShardManager().getShards(player);
    }

    public static boolean hasShards(UUID uuid, int amount) {
        return getShards(uuid) >= amount;
    }

    public static void addShards(OfflinePlayer player, int amount) {
        ensureInit();
        instance.getShardManager().addShards(player, amount);
    }

    public static boolean removeShards(OfflinePlayer player, int amount) {
        ensureInit();
        return instance.getShardManager().removeShards(player, amount);
    }

    public static void setShards(OfflinePlayer player, int amount) {
        ensureInit();
        instance.getShardManager().setShards(player, amount);
    }

    private static void ensureInit() {
        if (instance == null) {
            throw new IllegalStateException("XShardsAPI is not initialized!");
        }
    }
}
