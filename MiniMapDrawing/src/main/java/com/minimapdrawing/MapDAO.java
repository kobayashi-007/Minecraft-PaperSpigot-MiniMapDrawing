package com.minimapdrawing;

import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MapDAO {
    private final DBManager db;

    public MapDAO(DBManager db) {
        this.db = db;
    }

    public long saveMap(String ownerUuid, ItemStack item) throws SQLException, IOException {
        byte[] data = ItemSerializer.toBytes(item);
        String sql = "INSERT INTO minimap_maps (owner, created_at, item) VALUES (?, ?, ?)";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, ownerUuid);
            ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            ps.setBytes(3, data);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Failed to insert map record");
    }

    public MapRecord getMap(long id) throws SQLException, IOException, ClassNotFoundException {
        String sql = "SELECT owner, created_at, item FROM minimap_maps WHERE id = ?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String owner = rs.getString(1);
                    Timestamp ts = rs.getTimestamp(2);
                    byte[] data = rs.getBytes(3);
                    ItemStack item = ItemSerializer.fromBytes(data);
                    return new MapRecord(id, owner, ts.toLocalDateTime(), item);
                }
            }
        }
        return null;
    }

    public static class MapRecord {
        public final long id;
        public final String ownerUuid;
        public final LocalDateTime createdAt;
        public final ItemStack item;

        public MapRecord(long id, String ownerUuid, LocalDateTime createdAt, ItemStack item) {
            this.id = id;
            this.ownerUuid = ownerUuid;
            this.createdAt = createdAt;
            this.item = item;
        }
    }
}
