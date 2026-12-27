package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Captures single-line chat input from admins editing shop/leaderboard settings.
 * Always reopens the previous GUI when cancelled.
 */
public class ChatPromptManager implements Listener {
    private final XShards plugin;
    private final Map<UUID, PromptEntry> prompts = new ConcurrentHashMap<>();

    public ChatPromptManager(XShards plugin) {
        this.plugin = plugin;
    }

    public void prompt(Player player, String message, Consumer<String> onInput) {
        prompt(player, message, onInput, null);
    }

    public void prompt(Player player, String message, Consumer<String> onInput, Runnable onCancel) {
        player.closeInventory();
        prompts.put(player.getUniqueId(), new PromptEntry(onInput, onCancel));
        player.sendMessage(ColorUtil.colorize("&6[Editor] &e" + message + " &7(Type &ccancel &7to return)"));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PromptEntry entry = prompts.remove(player.getUniqueId());
        if (entry == null) {
            return;
        }
        event.setCancelled(true);
        String msg = event.getMessage().trim();
        if (msg.equalsIgnoreCase("cancel")) {
            player.sendMessage(ColorUtil.colorize("&cCancelled."));
            if (entry.onCancel != null) {
                Bukkit.getScheduler().runTask(plugin, entry.onCancel);
            }
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> entry.onInput.accept(msg));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        prompts.remove(event.getPlayer().getUniqueId());
    }

    private static class PromptEntry {
        final Consumer<String> onInput;
        final Runnable onCancel;

        PromptEntry(Consumer<String> onInput, Runnable onCancel) {
            this.onInput = onInput;
            this.onCancel = onCancel;
        }
    }
}
