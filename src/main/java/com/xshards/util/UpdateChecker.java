package com.xshards.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xshards.XShards;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Checks Modrinth asynchronously for newer XShards releases, caches the latest
 * version & changelog, and notifies OPs/admins on join.
 */
public class UpdateChecker {
    private static final String MODRINTH_API = "https://api.modrinth.com/v2/project/xshards/version";
    private static final String MODRINTH_URL = "https://modrinth.com/plugin/xshards/versions";
    private static final String APEX_URL = "https://apexhost.gg/akar1881";

    private final XShards plugin;
    private volatile String latestVersion;
    private volatile String latestChangelog;
    private volatile boolean updateAvailable = false;

    public UpdateChecker(XShards plugin) {
        this.plugin = plugin;
        checkAsync();
    }

    public void checkAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(MODRINTH_API).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("User-Agent", "XShards/" + plugin.getDescription().getVersion());

                if (conn.getResponseCode() != 200) {
                    return;
                }

                try (InputStreamReader reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                    @SuppressWarnings("deprecation")
                    JsonArray versions = new JsonParser().parse(reader).getAsJsonArray();
                    if (versions.size() == 0) {
                        return;
                    }
                    JsonObject newest = versions.get(0).getAsJsonObject();
                    String remoteVer = newest.get("version_number").getAsString();
                    String changelog = newest.has("changelog") && !newest.get("changelog").isJsonNull()
                            ? newest.get("changelog").getAsString()
                            : "No changelog provided.";

                    this.latestVersion = remoteVer;
                    this.latestChangelog = changelog;
                    String current = plugin.getDescription().getVersion();
                    this.updateAvailable = isNewer(remoteVer, current);

                    if (this.updateAvailable) {
                        plugin.getLogger().info("New XShards version available on Modrinth: v" + remoteVer + " (current: v" + current + ")");
                    }
                }
            } catch (Exception ignored) {
                // Never spam console if server has no internet
            }
        });
    }

    public void notifyAdminOnJoin(Player player) {
        if (!player.isOp() && !player.hasPermission("xshards.admin")) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            // 1. Apex Hosting Partner tip (clickable)
            TextComponent apexPrefix = new TextComponent(ColorUtil.colorize("&6[XShards] &7Server feeling laggy? Try &bApex Hosting &7for lag-free hosting! "));
            TextComponent apexLink = new TextComponent(ColorUtil.colorize("&a&l[Click Here]"));
            apexLink.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, APEX_URL));
            apexLink.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                    new ComponentBuilder(ColorUtil.colorize("&eOpen " + APEX_URL)).create()));
            apexPrefix.addExtra(apexLink);
            player.spigot().sendMessage(apexPrefix);

            // 2. Modrinth Update Notice + Clickable "Wanna see changelog?"
            if (updateAvailable && latestVersion != null) {
                player.sendMessage(ColorUtil.colorize(
                        "&6[XShards] &eA new version (&a" + latestVersion + "&e) is available! "
                                + "Please make sure to update to the newest version so you don't lose new features and bug fixes."));

                TextComponent downloadBtn = new TextComponent(ColorUtil.colorize("&a&l[Download on Modrinth]"));
                downloadBtn.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, MODRINTH_URL));
                downloadBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        new ComponentBuilder(ColorUtil.colorize("&7Open Modrinth versions page")).create()));

                TextComponent spacer = new TextComponent("  ");

                TextComponent changelogBtn = new TextComponent(ColorUtil.colorize("&d&l[Wanna see changelog?]"));
                changelogBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/xshards changelog"));
                changelogBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        new ComponentBuilder(ColorUtil.colorize("&7Click to view the v" + latestVersion + " changelog in chat")).create()));

                downloadBtn.addExtra(spacer);
                downloadBtn.addExtra(changelogBtn);
                player.spigot().sendMessage(downloadBtn);
            }
        }, 40L);
    }

    public void sendChangelog(CommandSender sender) {
        if (latestVersion == null || latestChangelog == null) {
            sender.sendMessage(ColorUtil.colorize("&cNo changelog loaded yet. Please try again in a moment."));
            return;
        }
        sender.sendMessage(ColorUtil.colorize("&6&m=========&r &6&lXShards v" + latestVersion + " Changelog &6&m========="));
        String[] lines = latestChangelog.split("\r?\n");
        int shown = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            // Clean markdown syntax for crisp in-game chat readability
            String clean = trimmed.replace("### ", "&e&l").replace("## ", "&6&l").replace("**", "");
            sender.sendMessage(ColorUtil.colorize("&7" + clean));
            if (++shown >= 25) {
                sender.sendMessage(ColorUtil.colorize("&8... (Full changelog on Modrinth: &b" + MODRINTH_URL + "&8)"));
                break;
            }
        }
        sender.sendMessage(ColorUtil.colorize("&6&m=========================================="));
    }

    private boolean isNewer(String remote, String current) {
        String r = remote.replaceFirst("^v", "").trim();
        String c = current.replaceFirst("^v", "").trim();
        if (r.equalsIgnoreCase(c)) {
            return false;
        }
        String[] rp = r.split("\\.");
        String[] cp = c.split("\\.");
        int len = Math.max(rp.length, cp.length);
        for (int i = 0; i < len; i++) {
            int rv = i < rp.length ? parsePart(rp[i]) : 0;
            int cv = i < cp.length ? parsePart(cp[i]) : 0;
            if (rv != cv) {
                return rv > cv;
            }
        }
        return false;
    }

    private int parsePart(String part) {
        try {
            return Integer.parseInt(part.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
