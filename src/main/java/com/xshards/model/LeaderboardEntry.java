package com.xshards.model;

import java.util.UUID;

public class LeaderboardEntry {
    private final UUID uuid;
    private final String playerName;
    private final int shards;

    public LeaderboardEntry(UUID uuid, String playerName, int shards) {
        this.uuid = uuid;
        this.playerName = playerName;
        this.shards = shards;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getShards() {
        return shards;
    }
}
