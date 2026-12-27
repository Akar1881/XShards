package com.xshards.storage;

import com.xshards.XShards;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates all database tables and applies idempotent schema migrations
 * for older XShards databases (e.g., adding missing display_name/lore columns).
 */
public class SchemaMigrator {
    private final XShards plugin;
    private final DatabaseManager db;

    public SchemaMigrator(XShards plugin, DatabaseManager db) {
        this.plugin = plugin;
        this.db = db;
    }

    public void migrate() throws SQLException {
        try (Connection conn = db.getConnection();
             Statement stmt = conn.createStatement()) {
            if (db.isMySQL()) {
                createMySQLTables(stmt);
            } else {
                createSQLiteTables(stmt);
            }
            ensureShopItemColumns(conn);
        }
    }

    private void createMySQLTables(Statement stmt) throws SQLException {
        stmt.execute("CREATE TABLE IF NOT EXISTS player_shards ("
                + "uuid VARCHAR(36) PRIMARY KEY, "
                + "player_name VARCHAR(16) NOT NULL, "
                + "shards INT NOT NULL DEFAULT 0"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        stmt.execute("CREATE TABLE IF NOT EXISTS shop_items ("
                + "slot INT PRIMARY KEY, "
                + "item_data MEDIUMBLOB NOT NULL, "
                + "price DOUBLE NOT NULL, "
                + "display_name VARCHAR(256), "
                + "lore LONGTEXT"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        stmt.execute("CREATE TABLE IF NOT EXISTS afk_location ("
                + "id INT PRIMARY KEY AUTO_INCREMENT, "
                + "world VARCHAR(64) NOT NULL, "
                + "x DOUBLE NOT NULL, "
                + "y DOUBLE NOT NULL, "
                + "z DOUBLE NOT NULL, "
                + "yaw FLOAT NOT NULL DEFAULT 0, "
                + "pitch FLOAT NOT NULL DEFAULT 0"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        stmt.execute("CREATE TABLE IF NOT EXISTS player_locations ("
                + "uuid VARCHAR(36) PRIMARY KEY, "
                + "world VARCHAR(64) NOT NULL, "
                + "x DOUBLE NOT NULL, "
                + "y DOUBLE NOT NULL, "
                + "z DOUBLE NOT NULL, "
                + "yaw FLOAT NOT NULL, "
                + "pitch FLOAT NOT NULL"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        stmt.execute("CREATE TABLE IF NOT EXISTS daily_rewards ("
                + "uuid VARCHAR(36) PRIMARY KEY, "
                + "last_reward_date VARCHAR(16), "
                + "streak_days INT NOT NULL DEFAULT 0, "
                + "multiplier DOUBLE NOT NULL DEFAULT 1.0, "
                + "stage VARCHAR(20) NOT NULL DEFAULT 'easy'"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        stmt.execute("CREATE TABLE IF NOT EXISTS shop_categories ("
                + "id VARCHAR(64) PRIMARY KEY, "
                + "display_name VARCHAR(256) NOT NULL, "
                + "title VARCHAR(256) NOT NULL, "
                + "slot INT NOT NULL, "
                + "size INT NOT NULL DEFAULT 27, "
                + "icon_data MEDIUMBLOB NOT NULL, "
                + "lore LONGTEXT, "
                + "start_date VARCHAR(32), "
                + "end_date VARCHAR(32)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        stmt.execute("CREATE TABLE IF NOT EXISTS shop_category_items ("
                + "category_id VARCHAR(64) NOT NULL, "
                + "slot INT NOT NULL, "
                + "item_data MEDIUMBLOB NOT NULL, "
                + "price DOUBLE NOT NULL, "
                + "display_name VARCHAR(256), "
                + "lore LONGTEXT, "
                + "max_stock INT NOT NULL DEFAULT -1, "
                + "current_stock INT NOT NULL DEFAULT -1, "
                + "auto_restock BOOLEAN NOT NULL DEFAULT FALSE, "
                + "restock_interval_minutes INT NOT NULL DEFAULT 0, "
                + "last_restock BIGINT NOT NULL DEFAULT 0, "
                + "PRIMARY KEY (category_id, slot)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");
    }

    private void createSQLiteTables(Statement stmt) throws SQLException {
        stmt.execute("CREATE TABLE IF NOT EXISTS player_shards ("
                + "uuid TEXT PRIMARY KEY, "
                + "player_name TEXT NOT NULL, "
                + "shards INTEGER NOT NULL DEFAULT 0"
                + ");");

        stmt.execute("CREATE TABLE IF NOT EXISTS shop_items ("
                + "slot INTEGER PRIMARY KEY, "
                + "item_data BLOB NOT NULL, "
                + "price REAL NOT NULL, "
                + "display_name TEXT, "
                + "lore TEXT"
                + ");");

        stmt.execute("CREATE TABLE IF NOT EXISTS afk_location ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "world TEXT NOT NULL, "
                + "x REAL NOT NULL, "
                + "y REAL NOT NULL, "
                + "z REAL NOT NULL, "
                + "yaw REAL NOT NULL DEFAULT 0, "
                + "pitch REAL NOT NULL DEFAULT 0"
                + ");");

        stmt.execute("CREATE TABLE IF NOT EXISTS player_locations ("
                + "uuid TEXT PRIMARY KEY, "
                + "world TEXT NOT NULL, "
                + "x REAL NOT NULL, "
                + "y REAL NOT NULL, "
                + "z REAL NOT NULL, "
                + "yaw REAL NOT NULL, "
                + "pitch REAL NOT NULL"
                + ");");

        stmt.execute("CREATE TABLE IF NOT EXISTS daily_rewards ("
                + "uuid TEXT PRIMARY KEY, "
                + "last_reward_date TEXT, "
                + "streak_days INTEGER NOT NULL DEFAULT 0, "
                + "multiplier REAL NOT NULL DEFAULT 1.0, "
                + "stage TEXT NOT NULL DEFAULT 'easy'"
                + ");");

        stmt.execute("CREATE TABLE IF NOT EXISTS shop_categories ("
                + "id TEXT PRIMARY KEY, "
                + "display_name TEXT NOT NULL, "
                + "title TEXT NOT NULL, "
                + "slot INTEGER NOT NULL, "
                + "size INTEGER NOT NULL DEFAULT 27, "
                + "icon_data BLOB NOT NULL, "
                + "lore TEXT, "
                + "start_date TEXT, "
                + "end_date TEXT"
                + ");");

        stmt.execute("CREATE TABLE IF NOT EXISTS shop_category_items ("
                + "category_id TEXT NOT NULL, "
                + "slot INTEGER NOT NULL, "
                + "item_data BLOB NOT NULL, "
                + "price REAL NOT NULL, "
                + "display_name TEXT, "
                + "lore TEXT, "
                + "max_stock INTEGER NOT NULL DEFAULT -1, "
                + "current_stock INTEGER NOT NULL DEFAULT -1, "
                + "auto_restock INTEGER NOT NULL DEFAULT 0, "
                + "restock_interval_minutes INTEGER NOT NULL DEFAULT 0, "
                + "last_restock INTEGER NOT NULL DEFAULT 0, "
                + "PRIMARY KEY (category_id, slot)"
                + ");");
    }

    /**
     * Fixes Issue #20: Older XShards databases created shop_items without
     * display_name and lore columns, causing SQLITE_ERROR on /store add.
     */
    private void ensureShopItemColumns(Connection conn) throws SQLException {
        if (!hasColumn(conn, "shop_items", "display_name")) {
            try (Statement s = conn.createStatement()) {
                s.execute(db.isMySQL()
                        ? "ALTER TABLE shop_items ADD COLUMN display_name VARCHAR(256)"
                        : "ALTER TABLE shop_items ADD COLUMN display_name TEXT");
                plugin.getLogger().info("Migrated database: added shop_items.display_name column.");
            }
        }
        if (!hasColumn(conn, "shop_items", "lore")) {
            try (Statement s = conn.createStatement()) {
                s.execute(db.isMySQL()
                        ? "ALTER TABLE shop_items ADD COLUMN lore LONGTEXT"
                        : "ALTER TABLE shop_items ADD COLUMN lore TEXT");
                plugin.getLogger().info("Migrated database: added shop_items.lore column.");
            }
        }
        if (!hasColumn(conn, "afk_location", "yaw")) {
            try (Statement s = conn.createStatement()) {
                s.execute(db.isMySQL()
                        ? "ALTER TABLE afk_location ADD COLUMN yaw FLOAT NOT NULL DEFAULT 0"
                        : "ALTER TABLE afk_location ADD COLUMN yaw REAL NOT NULL DEFAULT 0");
                s.execute(db.isMySQL()
                        ? "ALTER TABLE afk_location ADD COLUMN pitch FLOAT NOT NULL DEFAULT 0"
                        : "ALTER TABLE afk_location ADD COLUMN pitch REAL NOT NULL DEFAULT 0");
                plugin.getLogger().info("Migrated database: added afk_location yaw/pitch columns.");
            }
        }
    }

    private boolean hasColumn(Connection conn, String table, String column) throws SQLException {
        if (db.isMySQL()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?")) {
                ps.setString(1, table);
                ps.setString(2, column);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getInt(1) > 0;
                }
            }
        } else {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + table + ")")) {
                while (rs.next()) {
                    if (column.equalsIgnoreCase(rs.getString("name"))) {
                        return true;
                    }
                }
                return false;
            }
        }
    }
}
