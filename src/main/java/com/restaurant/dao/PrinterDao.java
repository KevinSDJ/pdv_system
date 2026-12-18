package com.restaurant.dao;

import com.restaurant.config.Database;
import com.restaurant.model.Printer;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PrinterDao {

    public List<Printer> findAll() throws SQLException {
        String sql = "SELECT * FROM printers ORDER BY role, name";
        List<Printer> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public List<Printer> findActiveByRole(String role) throws SQLException {
        String sql = "SELECT * FROM printers WHERE active = true AND role = ?";
        List<Printer> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public Optional<Printer> findById(long id) throws SQLException {
        String sql = "SELECT * FROM printers WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        }
        return Optional.empty();
    }

    public Printer insert(Printer p) throws SQLException {
        String sql = """
            INSERT INTO printers (name, ip, port, role, active)
            VALUES (?, ?, ?, ?, ?) RETURNING id, created_at
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getIp());
            ps.setInt(3, p.getPort());
            ps.setString(4, p.getRole());
            ps.setBoolean(5, p.isActive());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setId(rs.getLong("id"));
                    p.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
                }
            }
        }
        return p;
    }

    public void update(Printer p) throws SQLException {
        String sql = "UPDATE printers SET name=?, ip=?, port=?, role=?, active=? WHERE id=?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getIp());
            ps.setInt(3, p.getPort());
            ps.setString(4, p.getRole());
            ps.setBoolean(5, p.isActive());
            ps.setLong(6, p.getId());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM printers WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private Printer map(ResultSet rs) throws SQLException {
        Printer p = new Printer();
        p.setId(rs.getLong("id"));
        p.setName(rs.getString("name"));
        p.setIp(rs.getString("ip"));
        p.setPort(rs.getInt("port"));
        p.setRole(rs.getString("role"));
        p.setActive(rs.getBoolean("active"));
        p.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        return p;
    }
}
