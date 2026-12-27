package com.xshards.storage;

import com.xshards.XShards;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;

/**
 * Thread-safe database connection manager powered by HikariCP.
 * Supports SQLite (single-writer WAL pool) and MySQL (configurable pool).
 */
public class DatabaseManager {
    private final XShards plugin;
    private HikariDataSource dataSource;
    private String storageType;

    public DatabaseManager(XShards plugin) {
        this.plugin = plugin;
        connect();
    }

    public void connect() {
        close();

        FileConfiguration config = plugin.getConfig();
        this.storageType = config.getString("storage.type", "sqlite").toLowerCase();

        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("XShards-Pool");

        if ("mysql".equals(storageType)) {
            String host = config.getString("storage.mysql.host", "localhost");
            int port = config.getInt("storage.mysql.port", 3306);
            String database = config.getString("storage.mysql.database", "xshards");
            String user = config.getString("storage.mysql.user", "root");
            String password = config.getString("storage.mysql.password", "password");
            boolean useSsl = config.getBoolean("storage.mysql.use-ssl", false);
            int poolSize = Math.max(2, config.getInt("storage.mysql.pool-size", 10));

            hikari.setDriverClassName("com.mysql.cj.jdbc.Driver");
            hikari.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database
                    + "?useSSL=" + useSsl + "&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8");
            hikari.setUsername(user);
            hikari.setPassword(password);
            hikari.setMaximumPoolSize(poolSize);
            hikari.setMinimumIdle(2);
            hikari.setConnectionTimeout(10000);
            hikari.setIdleTimeout(600000);
            hikari.setMaxLifetime(1800000);
        } else {
            this.storageType = "sqlite";
            String configuredPath = config.getString("storage.sqlite.file", "storage/xshards.db");
            File dbFile = resolveSqliteFile(configuredPath);
            File parent = dbFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            hikari.setDriverClassName("org.sqlite.JDBC");
            hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            // Single connection pool for SQLite prevents SQLITE_BUSY and closed-statement races
            hikari.setMaximumPoolSize(1);
            hikari.setConnectionInitSql("PRAGMA foreign_keys = ON; PRAGMA journal_mode = WAL; PRAGMA busy_timeout = 5000;");
        }

        try {
            this.dataSource = new HikariDataSource(hikari);
            new SchemaMigrator(plugin, this).migrate();
            plugin.getLogger().info("Connected to " + storageType.toUpperCase() + " database.");
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to initialize " + storageType.toUpperCase() + " database!", e);
        }
    }

    private File resolveSqliteFile(String path) {
        File raw = new File(path);
        if (raw.isAbsolute()) {
            return raw;
        }
        // Normalize legacy "plugins/XShards/..." or "plugins/Xshards/..." paths into plugin.getDataFolder()
        String normalized = path.replace('\\', '/');
        if (normalized.toLowerCase().startsWith("plugins/xshards/")) {
            normalized = normalized.substring("plugins/xshards/".length());
        }
        return new File(plugin.getDataFolder(), normalized);
    }

    public Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            throw new SQLException("Database connection pool is not initialized.");
        }
        return dataSource.getConnection();
    }

    public boolean isMySQL() {
        return "mysql".equals(storageType);
    }

    public String getStorageType() {
        return storageType;
    }

    public boolean isConnected() {
        return dataSource != null && !dataSource.isClosed();
    }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
