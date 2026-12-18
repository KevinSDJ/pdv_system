package com.restaurant.dao;

import com.restaurant.config.Database;
import com.restaurant.model.Supplier;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupplierDao {

    public List<Supplier> findAll() throws SQLException {
        String sql = "SELECT * FROM suppliers ORDER BY name";
        List<Supplier> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Supplier insert(Supplier s) throws SQLException {
        String sql = """
            INSERT INTO suppliers (name, contact, phone, email, notes, active)
            VALUES (?, ?, ?, ?, ?, ?) RETURNING id, created_at
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getName());
            ps.setString(2, s.getContact());
            ps.setString(3, s.getPhone());
            ps.setString(4, s.getEmail());
            ps.setString(5, s.getNotes());
            ps.setBoolean(6, s.isActive());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    s.setId(rs.getLong("id"));
                    s.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
                }
            }
        }
        return s;
    }

    public void update(Supplier s) throws SQLException {
        String sql = "UPDATE suppliers SET name=?, contact=?, phone=?, email=?, notes=?, active=? WHERE id=?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getName());
            ps.setString(2, s.getContact());
            ps.setString(3, s.getPhone());
            ps.setString(4, s.getEmail());
            ps.setString(5, s.getNotes());
            ps.setBoolean(6, s.isActive());
            ps.setLong(7, s.getId());
            ps.executeUpdate();
        }
    }

    private Supplier map(ResultSet rs) throws SQLException {
        Supplier s = new Supplier();
        s.setId(rs.getLong("id"));
        s.setName(rs.getString("name"));
        s.setContact(rs.getString("contact"));
        s.setPhone(rs.getString("phone"));
        s.setEmail(rs.getString("email"));
        s.setNotes(rs.getString("notes"));
        s.setActive(rs.getBoolean("active"));
        s.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        return s;
    }
}
