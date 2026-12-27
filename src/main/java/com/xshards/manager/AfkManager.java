package com.xshards.manager;

import com.xshards.XShards;
import com.xshards.config.MessageManager;
import com.xshards.storage.DatabaseManager;
import com.xshards.util.ActionBarUtil;
import com.xshards.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Manages the AFK reward system: safe teleportation with countdown,
 * persistent AFK area location, and periodic shard earning.
 * Never touches player inventories.
 */
public class AfkManager {
    private final XShards plugin;
    private final DatabaseManager db;
    private final ShardManager shardManager;
    private final MessageManager messages;

    private Location afkLocation;
    private final Set<UUID> afkPlayers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Location> previousLocations = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> pendingTeleports = new ConcurrentHashMap<>();
    private final Map<UUID, BossBar> pendingBars = new ConcurrentHashMap<>();
    private final Map<UUID, Location> pendingStartLocations = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> earnTimers = new ConcurrentHashMap<>();
    private BukkitTask earnTask;

    public AfkManager(XShards plugin, DatabaseManager db, ShardManager shardManager, MessageManager messages) {
        this.plugin = plugin;
        this.db = db;
        this.shardManager = shardManager;
        this.messages = messages;
        loadAfkLocation();
        startEarnLoop();
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("earning.afk.enabled", true);
    }

    public boolean isAfk(UUID uuid) {
        return afkPlayers.contains(uuid);
    }

    public boolean isPending(UUID uuid) {
        return pendingTeleports.containsKey(uuid);
    }

    public Location getAfkLocation() {
        return afkLocation == null ? null : afkLocation.clone();
    }

    public void setAfkLocation(Location location) {
        this.afkLocation = location.clone();
        Runnable task = () -> {
            try (Connection conn = db.getConnection()) {
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM afk_location")) {
                    del.executeUpdate();
                }
                try (PreparedStatement ins = conn.prepareStatement(
                        "INSERT INTO afk_location (world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?)")) {
                    ins.setString(1, location.getWorld().getName());
                    ins.setDouble(2, location.getX());
                    ins.setDouble(3, location.getY());
                    ins.setDouble(4, location.getZ());
                    ins.setFloat(5, location.getYaw());
                    ins.setFloat(6, location.getPitch());
                    ins.executeUpdate();
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save AFK location", e);
            }
        };
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
    }

    public void removeAfkLocation() {
        this.afkLocation = null;
        Runnable task = () -> {
            try (Connection conn = db.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM afk_location")) {
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to remove AFK location", e);
            }
        };
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
    }

    public void loadAfkLocation() {
        this.afkLocation = null;
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT world, x, y, z, yaw, pitch FROM afk_location LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String worldName = rs.getString("world");
                World world = Bukkit.getWorld(worldName);
                if (world != null) {
                    this.afkLocation = new Location(
                            world,
                            rs.getDouble("x"),
                            rs.getDouble("y"),
                            rs.getDouble("z"),
                            rs.getFloat("yaw"),
                            rs.getFloat("pitch")
                    );
                } else {
                    plugin.getLogger().warning("AFK location world '" + worldName + "' is not loaded yet.");
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load AFK location", e);
        }
    }

    public void startAfkTeleport(Player player) {
        UUID uuid = player.getUniqueId();
        if (!isEnabled()) {
            messages.send(player, "afk.disabled");
            return;
        }
        if (isAfk(uuid)) {
            messages.send(player, "afk.already-afk");
            return;
        }
        if (isPending(uuid)) {
            messages.send(player, "afk.already-pending");
            return;
        }
        if (afkLocation == null) {
            loadAfkLocation();
            if (afkLocation == null) {
                messages.send(player, "afk.no-location");
                return;
            }
        }

        int countdown = player.hasPermission("xshards.bypass.afkcountdown")
                ? 0
                : Math.max(0, plugin.getConfig().getInt("earning.afk.countdown-seconds", 5));
        if (countdown == 0) {
            enterAfk(player);
            return;
        }

        pendingStartLocations.put(uuid, player.getLocation().clone());
        messages.send(player, "afk.startup-message", "{seconds}", String.valueOf(countdown));

        BossBar bar = Bukkit.createBossBar(
                ColorUtil.colorize(messages.getRaw("afk.teleport-boss-bar").replace("{seconds}", String.valueOf(countdown))),
                BarColor.YELLOW,
                BarStyle.SOLID
        );
        bar.addPlayer(player);
        pendingBars.put(uuid, bar);

        BukkitTask task = new BukkitRunnable() {
            int remaining = countdown;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancelPending(uuid, false);
                    cancel();
                    return;
                }
                if (remaining <= 0) {
                    cleanupPending(uuid);
                    enterAfk(player);
                    cancel();
                    return;
                }
                bar.setProgress(Math.max(0.0, Math.min(1.0, (double) remaining / countdown)));
                bar.setTitle(ColorUtil.colorize(
                        messages.getRaw("afk.teleport-boss-bar").replace("{seconds}", String.valueOf(remaining))));
                ActionBarUtil.send(player,
                        messages.getRaw("afk.teleport-countdown").replace("{seconds}", String.valueOf(remaining)));
                remaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L);

        pendingTeleports.put(uuid, task);
    }

    public void checkMovement(Player player, Location to) {
        UUID uuid = player.getUniqueId();
        Location start = pendingStartLocations.get(uuid);
        if (start == null || to == null || start.getWorld() == null || !start.getWorld().equals(to.getWorld())) {
            return;
        }
        if (start.distanceSquared(to) > 0.25) {
            cancelPending(uuid, true);
        }
    }

    public void cancelPending(UUID uuid, boolean moved) {
        if (!pendingTeleports.containsKey(uuid)) {
            return;
        }
        cleanupPending(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && player.isOnline()) {
            messages.send(player, moved ? "afk.teleport-cancelled" : "afk.teleport-cancelled-manual");
        }
    }

    private void cleanupPending(UUID uuid) {
        BukkitTask task = pendingTeleports.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        BossBar bar = pendingBars.remove(uuid);
        if (bar != null) {
            bar.removeAll();
        }
        pendingStartLocations.remove(uuid);
    }

    private void enterAfk(Player player) {
        UUID uuid = player.getUniqueId();
        Location prev = player.getLocation().clone();
        previousLocations.put(uuid, prev);
        savePreviousLocationAsync(uuid, prev);

        afkPlayers.add(uuid);
        int interval = Math.max(1, plugin.getConfig().getInt("earning.afk.interval-seconds", 30));
        earnTimers.put(uuid, interval);

        player.teleport(afkLocation);
        messages.send(player, "afk.entered-mode");
    }

    public void exitAfk(Player player, boolean silent) {
        UUID uuid = player.getUniqueId();
        if (isPending(uuid)) {
            cancelPending(uuid, false);
            return;
        }
        if (!afkPlayers.remove(uuid)) {
            if (!silent) {
                messages.send(player, "afk.not-in-afk");
            }
            return;
        }
        earnTimers.remove(uuid);

        Location prev = previousLocations.remove(uuid);
        deletePreviousLocationAsync(uuid);

        if (prev != null && prev.getWorld() != null) {
            player.teleport(prev);
            if (!silent) {
                messages.send(player, "afk.exited-mode");
            }
        } else if (!silent) {
            messages.send(player, "afk.exited-mode-no-location");
        }
    }

    /**
     * If a player was left in AFK across a server crash/restart, restore their
     * previous location on next join cleanly.
     */
    public void handleJoin(Player player) {
        UUID uuid = player.getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Location saved = loadAndDeletePreviousLocation(uuid);
            if (saved != null && saved.getWorld() != null) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        player.teleport(saved);
                        messages.send(player, "afk.removed-on-join");
                    }
                });
            }
        });
    }

    public void handleQuit(Player player) {
        UUID uuid = player.getUniqueId();
        cleanupPending(uuid);
        if (afkPlayers.remove(uuid)) {
            earnTimers.remove(uuid);
            Location prev = previousLocations.remove(uuid);
            if (prev != null && prev.getWorld() != null) {
                player.teleport(prev);
                deletePreviousLocationAsync(uuid);
            }
        }
    }

    public void shutdown() {
        if (earnTask != null) {
            earnTask.cancel();
        }
        for (UUID uuid : Set.copyOf(pendingTeleports.keySet())) {
            cleanupPending(uuid);
        }
        for (UUID uuid : Set.copyOf(afkPlayers)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                exitAfk(player, true);
            }
        }
    }

    private void startEarnLoop() {
        earnTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!isEnabled() || afkPlayers.isEmpty()) {
                    return;
                }
                int interval = Math.max(1, plugin.getConfig().getInt("earning.afk.interval-seconds", 30));
                int amount = Math.max(1, plugin.getConfig().getInt("earning.afk.amount", 1));
                boolean sendMsg = plugin.getConfig().getBoolean("earning.afk.message-enabled", true);

                for (UUID uuid : Set.copyOf(afkPlayers)) {
                    Player player = Bukkit.getPlayer(uuid);
                    if (player == null || !player.isOnline()) {
                        afkPlayers.remove(uuid);
                        earnTimers.remove(uuid);
                        continue;
                    }
                    int left = earnTimers.getOrDefault(uuid, interval) - 1;
                    if (left <= 0) {
                        shardManager.addShards(player, amount);
                        if (sendMsg) {
                            messages.send(player, "afk.earned", "{amount}", String.valueOf(amount));
                        }
                        earnTimers.put(uuid, interval);
                    } else {
                        earnTimers.put(uuid, left);
                        String actionBar = messages.getRaw("afk.earn-countdown");
                        if (actionBar != null && !actionBar.isEmpty()) {
                            ActionBarUtil.send(player, actionBar.replace("{seconds}", String.valueOf(left)));
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void savePreviousLocationAsync(UUID uuid, Location loc) {
        Runnable task = () -> {
            String sql = db.isMySQL()
                    ? "INSERT INTO player_locations (uuid, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE world=VALUES(world), x=VALUES(x), y=VALUES(y), z=VALUES(z), yaw=VALUES(yaw), pitch=VALUES(pitch)"
                    : "INSERT OR REPLACE INTO player_locations (uuid, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = db.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, loc.getWorld().getName());
                ps.setDouble(3, loc.getX());
                ps.setDouble(4, loc.getY());
                ps.setDouble(5, loc.getZ());
                ps.setFloat(6, loc.getYaw());
                ps.setFloat(7, loc.getPitch());
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to save previous location for " + uuid, e);
            }
        };
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
    }

    private void deletePreviousLocationAsync(UUID uuid) {
        Runnable task = () -> {
            try (Connection conn = db.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM player_locations WHERE uuid = ?")) {
                ps.setString(1, uuid.toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to delete previous location for " + uuid, e);
            }
        };
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
    }

    private Location loadAndDeletePreviousLocation(UUID uuid) {
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT world, x, y, z, yaw, pitch FROM player_locations WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    World world = Bukkit.getWorld(rs.getString("world"));
                    Location loc = world == null ? null : new Location(
                            world,
                            rs.getDouble("x"),
                            rs.getDouble("y"),
                            rs.getDouble("z"),
                            rs.getFloat("yaw"),
                            rs.getFloat("pitch")
                    );
                    try (PreparedStatement del = conn.prepareStatement("DELETE FROM player_locations WHERE uuid = ?")) {
                        del.setString(1, uuid.toString());
                        del.executeUpdate();
                    }
                    return loc;
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to restore previous location for " + uuid, e);
        }
        return null;
    }
}
