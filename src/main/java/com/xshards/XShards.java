package com.xshards;

import com.xshards.api.XShardsAPI;
import com.xshards.command.AfkCommandHandler;
import com.xshards.command.CustomCommandManager;
import com.xshards.command.LeaderboardCommand;
import com.xshards.command.ShardsCommand;
import com.xshards.command.StoreCommand;
import com.xshards.command.TransferCommand;
import com.xshards.command.XShardsAdminCommand;
import com.xshards.config.MessageManager;
import com.xshards.gui.ChatPromptManager;
import com.xshards.gui.MenuListener;
import com.xshards.hook.PlaceholderHook;
import com.xshards.hook.VaultHook;
import com.xshards.listener.AfkListener;
import com.xshards.listener.ShardListener;
import com.xshards.manager.AfkManager;
import com.xshards.manager.DailyRewardManager;
import com.xshards.manager.LeaderboardManager;
import com.xshards.manager.ShardManager;
import com.xshards.manager.ShopManager;
import com.xshards.storage.DatabaseManager;
import com.xshards.structure.AfkPalaceAmbience;
import com.xshards.structure.AfkPalaceBuilder;
import com.xshards.util.UpdateChecker;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main entrypoint for XShards v2.0.0.
 */
public class XShards extends JavaPlugin {
    private MessageManager messageManager;
    private DatabaseManager databaseManager;
    private ShardManager shardManager;
    private ShopManager shopManager;
    private AfkManager afkManager;
    private DailyRewardManager dailyRewardManager;
    private LeaderboardManager leaderboardManager;
    private ShardListener shardListener;
    private ChatPromptManager chatPromptManager;
    private CustomCommandManager customCommandManager;
    private AfkPalaceBuilder afkPalaceBuilder;
    private AfkPalaceAmbience afkPalaceAmbience;
    private UpdateChecker updateChecker;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.messageManager = new MessageManager(this);
        this.databaseManager = new DatabaseManager(this);
        this.shardManager = new ShardManager(this, databaseManager);
        this.shopManager = new ShopManager(this, databaseManager);
        this.afkManager = new AfkManager(this, databaseManager, shardManager, messageManager);
        this.dailyRewardManager = new DailyRewardManager(this, databaseManager, shardManager, messageManager);
        this.leaderboardManager = new LeaderboardManager(this, databaseManager);
        this.chatPromptManager = new ChatPromptManager(this);
        this.afkPalaceBuilder = new AfkPalaceBuilder(this);
        this.afkPalaceAmbience = new AfkPalaceAmbience(this);
        this.updateChecker = new UpdateChecker(this);

        registerCommands();
        registerListeners();
        registerHooks();
        this.customCommandManager = new CustomCommandManager(this);
        getServer().getPluginManager().registerEvents(customCommandManager, this);

        XShardsAPI.init(this);
        getLogger().info("XShards v" + getDescription().getVersion() + " enabled successfully!");
    }

    @Override
    public void onDisable() {
        XShardsAPI.shutdown();
        if (customCommandManager != null) {
            customCommandManager.unregisterAll();
        }
        if (shardListener != null) {
            shardListener.shutdown();
        }
        if (leaderboardManager != null) {
            leaderboardManager.shutdown();
        }
        if (afkPalaceAmbience != null) {
            afkPalaceAmbience.stop();
        }
        if (afkManager != null) {
            afkManager.shutdown();
        }
        if (shopManager != null) {
            shopManager.shutdown();
        }
        if (shardManager != null) {
            shardManager.saveAllSync();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("XShards disabled.");
    }

    private void registerCommands() {
        ShardsCommand shardsCmd = new ShardsCommand(this);
        bindCommand("shards", shardsCmd, shardsCmd);

        StoreCommand storeCmd = new StoreCommand(this);
        bindCommand("store", storeCmd, storeCmd);

        TransferCommand transferCmd = new TransferCommand(this);
        bindCommand("transfer", transferCmd, transferCmd);

        LeaderboardCommand lbCmd = new LeaderboardCommand(this);
        bindCommand("leaderboard", lbCmd, lbCmd);

        AfkCommandHandler afkCmd = new AfkCommandHandler(this);
        bindCommand("afk", afkCmd, null);
        bindCommand("quitafk", afkCmd, null);
        bindCommand("imstuck", afkCmd, null);
        bindCommand("setafk", afkCmd, null);
        bindCommand("afkremove", afkCmd, null);

        XShardsAdminCommand adminCmd = new XShardsAdminCommand(this);
        bindCommand("xshards", adminCmd, adminCmd);
    }

    private void bindCommand(String name, org.bukkit.command.CommandExecutor executor,
                             org.bukkit.command.TabCompleter completer) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(executor);
            if (completer != null) {
                cmd.setTabCompleter(completer);
            }
        }
    }

    private void registerListeners() {
        this.shardListener = new ShardListener(this);
        getServer().getPluginManager().registerEvents(shardListener, this);
        getServer().getPluginManager().registerEvents(new AfkListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        getServer().getPluginManager().registerEvents(chatPromptManager, this);
    }

    private void registerHooks() {
        if (getConfig().getBoolean("placeholderapi.enabled", true)
                && Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHook(this).register();
            getLogger().info("PlaceholderAPI hooked successfully.");
        }
        VaultHook.registerIfEnabled(this);
    }

    public void reloadPlugin() {
        String previousStorage = databaseManager.getStorageType();
        reloadConfig();
        messageManager.reload();
        shopManager.loadAll();
        customCommandManager.reload();

        String newStorage = getConfig().getString("storage.type", "sqlite").toLowerCase();
        if (!previousStorage.equals(newStorage)) {
            getLogger().info("Storage type changed (" + previousStorage + " -> " + newStorage + "). Reconnecting...");
            shardManager.saveAllSync();
            databaseManager.connect();
            shardManager.loadAll();
            afkManager.loadAfkLocation();
        }
        shardListener.startPlaytimeTask();
        leaderboardManager.startRefreshTask();
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public ShardManager getShardManager() {
        return shardManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public AfkManager getAfkManager() {
        return afkManager;
    }

    public DailyRewardManager getDailyRewardManager() {
        return dailyRewardManager;
    }

    public LeaderboardManager getLeaderboardManager() {
        return leaderboardManager;
    }

    public ChatPromptManager getChatPromptManager() {
        return chatPromptManager;
    }

    public AfkPalaceBuilder getAfkPalaceBuilder() {
        return afkPalaceBuilder;
    }

    public AfkPalaceAmbience getAfkPalaceAmbience() {
        return afkPalaceAmbience;
    }

    public UpdateChecker getUpdateChecker() {
        return updateChecker;
    }
}
