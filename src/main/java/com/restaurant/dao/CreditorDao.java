package com.restaurant.dao;

import com.restaurant.config.Database;
import com.restaurant.model.Creditor;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CreditorDao {

    public List<Creditor> findAll() throws SQLException {
        String sql = "SELECT * FROM creditors ORDER BY paid, due_date NULLS LAST";
        List<Creditor> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Creditor insert(Creditor cr) throws SQLException {
        String sql = """
            INSERT INTO creditors (name, amount, due_date, paid, notes)
            VALUES (?, ?, ?, ?, ?) RETURNING id, created_at
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cr.getName());
            ps.setBigDecimal(2, cr.getAmount());
            if (cr.getDueDate() != null) ps.setObject(3, cr.getDueDate());
            else ps.setNull(3, Types.DATE);
            ps.setBoolean(4, cr.isPaid());
            ps.setString(5, cr.getNotes());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cr.setId(rs.getLong("id"));
                    cr.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
                }
            }
        }
        return cr;
    }

    public void update(Creditor cr) throws SQLException {
        String sql = "UPDATE creditors SET name=?, amount=?, due_date=?, paid=?, notes=? WHERE id=?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cr.getName());
            ps.setBigDecimal(2, cr.getAmount());
            if (cr.getDueDate() != null) ps.setObject(3, cr.getDueDate());
            else ps.setNull(3, Types.DATE);
            ps.setBoolean(4, cr.isPaid());
            ps.setString(5, cr.getNotes());
            ps.setLong(6, cr.getId());
            ps.executeUpdate();
        }
    }

    private Creditor map(ResultSet rs) throws SQLException {
        Creditor cr = new Creditor();
        cr.setId(rs.getLong("id"));
        cr.setName(rs.getString("name"));
        cr.setAmount(rs.getBigDecimal("amount"));
        Date d = rs.getDate("due_date");
        if (d != null) cr.setDueDate(d.toLocalDate());
        cr.setPaid(rs.getBoolean("paid"));
        cr.setNotes(rs.getString("notes"));
        cr.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        return cr;
    }
}
