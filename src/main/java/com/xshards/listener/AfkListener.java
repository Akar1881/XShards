package com.xshards.listener;

import com.xshards.XShards;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Protects AFK players from damage/griefing and enforces countdown movement checks.
 */
public class AfkListener implements Listener {
    private final XShards plugin;

    public AfkListener(XShards plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        if (plugin.getAfkManager().isPending(event.getPlayer().getUniqueId())) {
            plugin.getAfkManager().checkMovement(event.getPlayer(), event.getTo());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getAfkManager().isAfk(player.getUniqueId())) {
            return;
        }
        String lower = event.getMessage().toLowerCase().trim();
        if (lower.equals("/quitafk") || lower.startsWith("/quitafk ")) {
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
