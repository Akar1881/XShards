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
 * Captures single-line chat input from admins editing shop settings in-game.
 */
public class ChatPromptManager implements Listener {
    private final XShards plugin;
    private final Map<UUID, Consumer<String>> prompts = new ConcurrentHashMap<>();

    public ChatPromptManager(XShards plugin) {
        this.plugin = plugin;
    }

    public void prompt(Player player, String message, Consumer<String> onInput) {
        player.closeInventory();
        prompts.put(player.getUniqueId(), onInput);
        player.sendMessage(ColorUtil.colorize("&6[Shop Editor] &e" + message + " &7(Type &ccancel &7to abort)"));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        Consumer<String> callback = prompts.remove(player.getUniqueId());
        if (callback == null) {
            return;
        }
        event.setCancelled(true);
        String msg = event.getMessage().trim();
        if (msg.equalsIgnoreCase("cancel")) {
            player.sendMessage(ColorUtil.colorize("&cCancelled."));
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> callback.accept(msg));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        prompts.remove(event.getPlayer().getUniqueId());
    }
}
