package com.xshards.command;

import com.xshards.XShards;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/**
 * Dynamically registers custom single-word commands from commands.yml into
 * Bukkit's CommandMap and enforces built-in-commands enable/disable toggles.
 */
public class CustomCommandManager implements Listener {
    private final XShards plugin;
    private final File file;
    private final List<String> registeredNames = new ArrayList<>();
    private final Set<String> disabledBuiltIns = new HashSet<>();

    public CustomCommandManager(XShards plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "commands.yml");
        reload();
    }

    public void reload() {
        unregisterAll();

        if (!file.exists()) {
            plugin.saveResource("commands.yml", false);
        }

        CommandMap commandMap = getCommandMap();
        if (commandMap == null) {
            plugin.getLogger().warning("Could not access Bukkit CommandMap; custom commands disabled.");
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        disabledBuiltIns.clear();
        ConfigurationSection builtInSec = yaml.getConfigurationSection("built-in-commands");
        if (builtInSec != null) {
            for (String key : builtInSec.getKeys(false)) {
                if (!builtInSec.getBoolean(key + ".enabled", true)) {
                    disabledBuiltIns.add(key.toLowerCase());
                }
            }
        }

        ConfigurationSection section = yaml.getConfigurationSection("custom-commands");
        if (section == null) {
            return;
        }

        for (String rawName : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(rawName);
            if (entry == null || !entry.getBoolean("enabled", true)) {
                continue;
            }

            String cmdName = rawName.trim().toLowerCase();
            if (cmdName.isEmpty() || cmdName.contains(" ") || cmdName.equals("xshards")) {
                plugin.getLogger().warning("Skipping invalid custom command '" + rawName + "': must be a single word and not 'xshards'.");
                continue;
            }

            String target = entry.getString("target", "").trim();
            if (target.isEmpty()) {
                continue;
            }
            if (target.startsWith("/")) {
                target = target.substring(1);
            }

            String description = entry.getString("description", "Custom XShards command");
            List<String> aliases = entry.getStringList("aliases");
            String permission = entry.getString("permission", "");
            final String finalTarget = target;

            BukkitCommand dynamicCmd = new BukkitCommand(cmdName, description, "/" + cmdName, aliases) {
                @Override
                public boolean execute(CommandSender sender, String label, String[] args) {
                    if (!permission.isEmpty() && !sender.hasPermission(permission)) {
                        plugin.getMessageManager().send(sender, "command.no-permission");
                        return true;
                    }
                    StringBuilder full = new StringBuilder(finalTarget);
                    for (String arg : args) {
                        full.append(' ').append(arg);
                    }
                    Bukkit.dispatchCommand(sender, full.toString());
                    return true;
                }

                @Override
                public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
                    return Collections.emptyList();
                }
            };

            commandMap.register("xshards", dynamicCmd);
            registeredNames.add(cmdName);
            for (String alias : aliases) {
                registeredNames.add(alias.toLowerCase());
            }
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.updateCommands();
        }
        plugin.getLogger().info("Registered " + registeredNames.size() + " custom command(s) from commands.yml.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (disabledBuiltIns.isEmpty()) {
            return;
        }
        String raw = event.getMessage().trim();
        if (!raw.startsWith("/")) {
            return;
        }
        String label = raw.substring(1).split(" ")[0].toLowerCase();
        if (label.contains(":")) {
            label = label.substring(label.indexOf(':') + 1);
        }
        if (disabledBuiltIns.contains(label)) {
            event.setCancelled(true);
            plugin.getMessageManager().send(event.getPlayer(), "command.feature-disabled");
        }
    }

    @SuppressWarnings("unchecked")
    public void unregisterAll() {
        if (registeredNames.isEmpty()) {
            return;
        }
        CommandMap commandMap = getCommandMap();
        if (commandMap != null) {
            try {
                Field knownField = commandMap.getClass().getDeclaredField("knownCommands");
                knownField.setAccessible(true);
                Map<String, Command> known = (Map<String, Command>) knownField.get(commandMap);
                for (String name : registeredNames) {
                    known.remove(name);
                    known.remove("xshards:" + name);
                }
            } catch (Exception ignored) {
            }
        }
        registeredNames.clear();
    }

    private CommandMap getCommandMap() {
        try {
            Method m = Bukkit.getServer().getClass().getMethod("getCommandMap");
            return (CommandMap) m.invoke(Bukkit.getServer());
        } catch (Exception e) {
            try {
                Field f = Bukkit.getServer().getClass().getDeclaredField("commandMap");
                f.setAccessible(true);
                return (CommandMap) f.get(Bukkit.getServer());
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to reflect CommandMap", ex);
                return null;
            }
        }
    }
}
