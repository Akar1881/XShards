package com.xshards.config;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Loads, reloads, and formats localized messages from messages.yml.
 */
public class MessageManager {
    private final XShards plugin;
    private File messagesFile;
    private FileConfiguration messages;

    public MessageManager(XShards plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(messagesFile);

        InputStream defaultStream = plugin.getResource("messages.yml");
        if (defaultStream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
            messages.setDefaults(defaults);
        }
    }

    public String getRaw(String key) {
        return messages.getString(key, "");
    }

    public String get(String key) {
        String raw = getRaw(key);
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        if (messages.getBoolean("settings.use-prefix", false)) {
            String prefix = messages.getString("settings.prefix", "");
            return ColorUtil.colorize(prefix + raw);
        }
        return ColorUtil.colorize(raw);
    }

    public String get(String key, String... replacements) {
        String msg = get(key);
        if (msg.isEmpty()) {
            return "";
        }
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            msg = msg.replace(replacements[i], replacements[i + 1]);
        }
        return msg;
    }

    public void send(CommandSender sender, String key, String... replacements) {
        if (sender == null) {
            return;
        }
        if (!messages.getBoolean("settings.messages-enabled", true) && !key.startsWith("command.")) {
            return;
        }
        String formatted = get(key, replacements);
        if (!formatted.isEmpty()) {
            sender.sendMessage(formatted);
        }
    }
}
