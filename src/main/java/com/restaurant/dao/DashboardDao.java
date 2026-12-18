package com.restaurant.dao;

import com.restaurant.config.Database;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardDao {

    public BigDecimal salesToday() throws SQLException {
        return salesBetween(LocalDate.now(), LocalDate.now());
    }

    public BigDecimal salesThisMonth() throws SQLException {
        LocalDate now = LocalDate.now();
        return salesBetween(now.withDayOfMonth(1), now);
    }

    public BigDecimal salesBetween(LocalDate from, LocalDate to) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(total), 0) FROM orders
            WHERE status <> 'CANCELLED' AND created_at::date BETWEEN ? AND ?
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal(1);
            }
        }
        return BigDecimal.ZERO;
    }

    public BigDecimal expensesBetween(LocalDate from, LocalDate to) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(amount), 0) FROM cash_movements
            WHERE type = 'EXPENSE' AND movement_date BETWEEN ? AND ?
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal(1);
            }
        }
        return BigDecimal.ZERO;
    }

    public BigDecimal incomeBetween(LocalDate from, LocalDate to) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(amount), 0) FROM cash_movements
            WHERE type = 'INCOME' AND movement_date BETWEEN ? AND ?
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal(1);
            }
        }
        return BigDecimal.ZERO;
    }

    public long orderCountToday() throws SQLException {
        String sql = "SELECT COUNT(*) FROM orders WHERE created_at::date = CURRENT_DATE AND status <> 'CANCELLED'";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getLong(1);
        }
        return 0;
    }

    public Map<String, BigDecimal> salesByDayLastDays(int days) throws SQLException {
        String sql = """
            SELECT created_at::date AS d, COALESCE(SUM(total), 0) AS total
            FROM orders
            WHERE status <> 'CANCELLED' AND created_at::date >= CURRENT_DATE - ?::int
            GROUP BY d ORDER BY d
            """;
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, days - 1);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getDate("d").toLocalDate().toString(), rs.getBigDecimal("total"));
                }
            }
        }
        return map;
    }

    public Map<String, Integer> topProducts(int limit) throws SQLException {
        String sql = """
            SELECT p.name, SUM(oi.quantity) AS qty
            FROM order_items oi
            JOIN products p ON p.id = oi.product_id
            JOIN orders o ON o.id = oi.order_id
            WHERE o.status <> 'CANCELLED'
            GROUP BY p.name
            ORDER BY qty DESC
            LIMIT ?
            """;
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("name"), rs.getInt("qty"));
                }
            }
        }
        return map;
    }
}
