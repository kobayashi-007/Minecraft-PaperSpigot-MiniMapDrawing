package com.minimapdrawing;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.SQLException;

public class DBManager {
    private final HikariDataSource ds;

    public DBManager(JavaPlugin plugin) {
        String host = plugin.getConfig().getString("database.host", "127.0.0.1");
        int port = plugin.getConfig().getInt("database.port", 3306);
        String database = plugin.getConfig().getString("database.database", "minimapdrawing");
        String user = plugin.getConfig().getString("database.username", "root");
        String pass = plugin.getConfig().getString("database.password", "");
        boolean useSSL = plugin.getConfig().getBoolean("database.useSSL", false);

        HikariConfig cfg = new HikariConfig();
        String jdbc = String.format("jdbc:mysql://%s:%d/%s?useSSL=%s&serverTimezone=UTC", host, port, database, useSSL);
        cfg.setJdbcUrl(jdbc);
        cfg.setUsername(user);
        cfg.setPassword(pass);
        cfg.setMaximumPoolSize(4);
        cfg.setPoolName("MiniMapDrawingPool");

        ds = new HikariDataSource(cfg);
        try (Connection conn = getConnection()) {
            conn.createStatement().executeUpdate("CREATE TABLE IF NOT EXISTS minimap_maps (id BIGINT AUTO_INCREMENT PRIMARY KEY, owner VARCHAR(64), created_at DATETIME, item LONGBLOB)");
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to initialize database: " + ex.getMessage());
        }
    }

    public Connection getConnection() throws SQLException {
        return ds.getConnection();
    }

    public void close() {
        if (ds != null) ds.close();
    }
}
