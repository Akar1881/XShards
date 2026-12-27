package com.xshards.hook;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/**
 * PlaceholderAPI expansion for XShards.
 * Supports both player-scoped and server-wide (hologram) placeholders.
 */
public class PlaceholderHook extends PlaceholderExpansion {
    private final XShards plugin;

    public PlaceholderHook(XShards plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "xshards";
    }

    @Override
    public String getAuthor() {
        return "Akar1881";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params == null) {
            return "";
        }
        String key = params.toLowerCase();

        // Server-wide leaderboard placeholders (work even when player == null, e.g., DecentHolograms)
        if (key.startsWith("top_name_")) {
            try {
                int rank = Integer.parseInt(key.substring("top_name_".length()));
                return plugin.getLeaderboardManager().getPlayerAtRank(rank);
            } catch (NumberFormatException e) {
                return "None";
            }
        }
        if (key.startsWith("top_shards_")) {
            try {
                int rank = Integer.parseInt(key.substring("top_shards_".length()));
                return String.valueOf(plugin.getLeaderboardManager().getShardsAtRank(rank));
            } catch (NumberFormatException e) {
                return "0";
            }
        }

        if (player == null) {
            return "";
        }

        switch (key) {
            case "playershards":
            case "shards":
                return String.valueOf(plugin.getShardManager().getShards(player));
            case "shards_formatted":
                return ColorUtil.formatNumber(plugin.getShardManager().getShards(player));
            case "rank":
                int rank = plugin.getLeaderboardManager().getPlayerRank(player.getUniqueId());
                return rank > 0 ? String.valueOf(rank) : "N/A";
            case "streak":
                return String.valueOf(plugin.getDailyRewardManager().getStreakDays(player.getUniqueId()));
            default:
                return null;
        }
    }
}
