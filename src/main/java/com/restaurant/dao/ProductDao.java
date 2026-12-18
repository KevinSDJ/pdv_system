package com.restaurant.dao;

import com.restaurant.config.Database;
import com.restaurant.model.Product;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductDao {

    public List<Product> findAll(boolean onlyActive) throws SQLException {
        String sql = "SELECT * FROM products" + (onlyActive ? " WHERE active = true" : "") + " ORDER BY name";
        List<Product> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Optional<Product> findById(long id) throws SQLException {
        String sql = "SELECT * FROM products WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        }
        return Optional.empty();
    }

    public Product insert(Product p) throws SQLException {
        String sql = """
            INSERT INTO products (name, category, price, cost, stock, min_stock, print_target, active)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id, created_at
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setBigDecimal(3, p.getPrice());
            ps.setBigDecimal(4, p.getCost() != null ? p.getCost() : BigDecimal.ZERO);
            ps.setInt(5, p.getStock());
            ps.setInt(6, p.getMinStock());
            ps.setString(7, p.getPrintTarget() != null ? p.getPrintTarget() : "KITCHEN");
            ps.setBoolean(8, p.isActive());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setId(rs.getLong("id"));
                    p.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
                }
            }
        }
        return p;
    }

    public void update(Product p) throws SQLException {
        String sql = """
            UPDATE products SET name=?, category=?, price=?, cost=?, stock=?, min_stock=?,
            print_target=?, active=? WHERE id=?
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setBigDecimal(3, p.getPrice());
            ps.setBigDecimal(4, p.getCost());
            ps.setInt(5, p.getStock());
            ps.setInt(6, p.getMinStock());
            ps.setString(7, p.getPrintTarget());
            ps.setBoolean(8, p.isActive());
            ps.setLong(9, p.getId());
            ps.executeUpdate();
        }
    }

    public void adjustStock(long productId, int delta, String reason) throws SQLException {
        String update = "UPDATE products SET stock = stock + ? WHERE id = ?";
        String insert = "INSERT INTO stock_movements (product_id, quantity_change, reason) VALUES (?, ?, ?)";
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(update)) {
                    ps.setInt(1, delta);
                    ps.setLong(2, productId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(insert)) {
                    ps.setLong(1, productId);
                    ps.setInt(2, delta);
                    ps.setString(3, reason);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public List<Product> findLowStock() throws SQLException {
        String sql = "SELECT * FROM products WHERE active = true AND stock <= min_stock ORDER BY stock";
        List<Product> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    private Product map(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getLong("id"));
        p.setName(rs.getString("name"));
        p.setCategory(rs.getString("category"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setCost(rs.getBigDecimal("cost"));
        p.setStock(rs.getInt("stock"));
        p.setMinStock(rs.getInt("min_stock"));
        p.setPrintTarget(rs.getString("print_target"));
        p.setActive(rs.getBoolean("active"));
        p.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        return p;
    }
}
