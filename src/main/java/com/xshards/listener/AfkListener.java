package com.xshards.listener;

import com.xshards.XShards;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Ensures AFK mode is 100% peaceful, grief-proof, and escape-proof:
 * - No damage taken or dealt (no PvP)
 * - No hunger loss
 * - No block breaking, placing, buckets, or item drops/pickups
 * - No Ender Pearl / Chorus Fruit / exploit escapes outside the AFK area
 */
public class AfkListener implements Listener {
    private static final double MAX_AFK_RADIUS_SQ = 62.0 * 62.0;

    private final XShards plugin;

    public AfkListener(XShards plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        Player player = event.getPlayer();
        if (plugin.getAfkManager().isPending(player.getUniqueId())) {
            plugin.getAfkManager().checkMovement(player, event.getTo());
            return;
        }
        // Prevent escaping outside the AFK Citadel boundary
        if (plugin.getAfkManager().isAfk(player.getUniqueId())) {
            Location afkLoc = plugin.getAfkManager().getAfkLocation();
            if (afkLoc != null && afkLoc.getWorld() != null
                    && afkLoc.getWorld().equals(event.getTo().getWorld())
                    && event.getTo().distanceSquared(afkLoc) > MAX_AFK_RADIUS_SQ) {
                player.teleport(afkLoc);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getAfkManager().isAfk(player.getUniqueId())) {
            return;
        }
        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        if (cause == PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                || cause == PlayerTeleportEvent.TeleportCause.CHORUS_FRUIT
                || cause == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL
                || cause == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            event.setCancelled(true);
            plugin.getMessageManager().send(player, "afk.interaction-blocked");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getAfkManager().isAfk(player.getUniqueId())) {
            return;
        }
        String lower = event.getMessage().toLowerCase().trim();
        if (lower.equals("/quitafk") || lower.startsWith("/quitafk ")
                || lower.equals("/imstuck") || lower.startsWith("/imstuck ")) {
            return;
        }
        event.setCancelled(true);
        plugin.getMessageManager().send(player, "afk.commands-blocked");
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            if (plugin.getAfkManager().isAfk(player.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            Player attacker = (Player) event.getDamager();
            if (plugin.getAfkManager().isAfk(attacker.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            if (plugin.getAfkManager().isAfk(player.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (plugin.getAfkManager().isAfk(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            plugin.getMessageManager().send(event.getPlayer(), "afk.interaction-blocked");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (plugin.getAfkManager().isAfk(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            plugin.getMessageManager().send(event.getPlayer(), "afk.interaction-blocked");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (plugin.getAfkManager().isAfk(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (plugin.getAfkManager().isAfk(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.getAfkManager().isAfk(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player
                && plugin.getAfkManager().isAfk(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (plugin.getAfkManager().isAfk(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getAfkManager().handleQuit(event.getPlayer());
    }
}
