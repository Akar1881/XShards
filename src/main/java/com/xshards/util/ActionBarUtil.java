package com.xshards.util;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;

/**
 * Sends action bar messages using the standard Spigot 1.17+ API.
 */
public final class ActionBarUtil {
    private ActionBarUtil() {
    }

    public static void send(Player player, String message) {
        if (player == null || !player.isOnline() || message == null || message.isEmpty()) {
            return;
        }
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(ColorUtil.colorize(message)));
    }
}
