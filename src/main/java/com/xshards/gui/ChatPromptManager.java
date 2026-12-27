package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Captures single-line text input from admins using a Hypixel-style Sign GUI
 * (on 1.18+ / Paper 1.21-26.4+), with automatic fallback to chat on 1.17.
 * Leaving the sign blank (or typing 'cancel' in chat) cancels and reopens the previous GUI.
 */
public class ChatPromptManager implements Listener {
    private final XShards plugin;
    private final Map<UUID, PromptEntry> chatPrompts = new ConcurrentHashMap<>();
    private final Map<UUID, SignSession> signSessions = new ConcurrentHashMap<>();

    public ChatPromptManager(XShards plugin) {
        this.plugin = plugin;
    }

    public void prompt(Player player, String message, Consumer<String> onInput) {
        prompt(player, message, onInput, null);
    }

    public void prompt(Player player, String message, Consumer<String> onInput, Runnable onCancel) {
        player.closeInventory();
        if (tryOpenSignPrompt(player, message, onInput, onCancel)) {
            return;
        }
        // Fallback to chat prompt
        chatPrompts.put(player.getUniqueId(), new PromptEntry(onInput, onCancel));
        player.sendMessage(ColorUtil.colorize("&6[Editor] &e" + message + " &7(Type &ccancel &7to return)"));
    }

    private boolean tryOpenSignPrompt(Player player, String message, Consumer<String> onInput, Runnable onCancel) {
        try {
            Method openSign = player.getClass().getMethod("openSign", Sign.class);
            Location signLoc = player.getLocation().clone().add(0, 3, 0);
            if (signLoc.getBlockY() >= player.getWorld().getMaxHeight() - 1) {
                signLoc = player.getLocation().clone();
            }
            final Location finalSignLoc = signLoc;
            Block block = finalSignLoc.getBlock();
            BlockData previousData = block.getBlockData().clone();

            block.setType(Material.OAK_SIGN, false);
            if (!(block.getState() instanceof Sign)) {
                block.setBlockData(previousData, false);
                return false;
            }
            Sign sign = (Sign) block.getState();
            sign.setLine(0, "");
            sign.setLine(1, "^^^^^^^^^^^^^^^");
            sign.setLine(2, truncate(message, 15));
            sign.setLine(3, "Blank = Cancel");
            sign.update(true, false);

            SignSession session = new SignSession(finalSignLoc, previousData, onInput, onCancel);
            signSessions.put(player.getUniqueId(), session);

            // Open on next tick so the client receives the sign block state first
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline() || !signSessions.containsKey(player.getUniqueId())) {
                    restoreSign(session);
                    return;
                }
                try {
                    if (finalSignLoc.getBlock().getState() instanceof Sign) {
                        openSign.invoke(player, (Sign) finalSignLoc.getBlock().getState());
                    }
                } catch (Exception e) {
                    signSessions.remove(player.getUniqueId());
                    restoreSign(session);
                    chatPrompts.put(player.getUniqueId(), new PromptEntry(onInput, onCancel));
                    player.sendMessage(ColorUtil.colorize("&6[Editor] &e" + message + " &7(Type &ccancel &7to return)"));
                }
            }, 2L);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();
        SignSession session = signSessions.remove(player.getUniqueId());
        if (session == null) {
            return;
        }
        event.setCancelled(true);
        restoreSign(session);

        String line0 = event.getLine(0);
        String input = line0 == null ? "" : line0.trim();
        if (input.isEmpty() || input.equalsIgnoreCase("cancel")) {
            player.sendMessage(ColorUtil.colorize("&cCancelled."));
            if (session.onCancel != null) {
                Bukkit.getScheduler().runTask(plugin, session.onCancel);
            }
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> session.onInput.accept(input));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PromptEntry entry = chatPrompts.remove(player.getUniqueId());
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
        UUID uuid = event.getPlayer().getUniqueId();
        chatPrompts.remove(uuid);
        SignSession session = signSessions.remove(uuid);
        if (session != null) {
            restoreSign(session);
        }
    }

    private void restoreSign(SignSession session) {
        if (session.location.getWorld() != null) {
            session.location.getBlock().setBlockData(session.previousData, false);
        }
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static class PromptEntry {
        final Consumer<String> onInput;
        final Runnable onCancel;

        PromptEntry(Consumer<String> onInput, Runnable onCancel) {
            this.onInput = onInput;
            this.onCancel = onCancel;
        }
    }

    private static class SignSession {
        final Location location;
        final BlockData previousData;
        final Consumer<String> onInput;
        final Runnable onCancel;

        SignSession(Location location, BlockData previousData, Consumer<String> onInput, Runnable onCancel) {
            this.location = location;
            this.previousData = previousData;
            this.onInput = onInput;
            this.onCancel = onCancel;
        }
    }
}
