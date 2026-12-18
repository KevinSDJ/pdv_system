package com.restaurant.dao;

import com.restaurant.config.Database;
import com.restaurant.model.Order;
import com.restaurant.model.OrderItem;
import com.restaurant.model.Product;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OrderDao {

    private final ProductDao productDao = new ProductDao();

    public Order createWithItems(Order order) throws SQLException {
        String insertOrder = """
            INSERT INTO orders (order_number, source, table_number, status, total, notes)
            VALUES (?, ?, ?, ?, ?, ?) RETURNING id, created_at
            """;
        String insertItem = """
            INSERT INTO order_items (order_id, product_id, quantity, unit_price, notes)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(insertOrder)) {
                    ps.setString(1, order.getOrderNumber());
                    ps.setString(2, order.getSource() != null ? order.getSource() : "PHONE");
                    ps.setString(3, order.getTableNumber());
                    ps.setString(4, order.getStatus() != null ? order.getStatus() : "RECEIVED");
                    ps.setBigDecimal(5, order.getTotal() != null ? order.getTotal() : BigDecimal.ZERO);
                    ps.setString(6, order.getNotes());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            order.setId(rs.getLong("id"));
                            order.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
                        }
                    }
                }

                try (PreparedStatement ps = c.prepareStatement(insertItem)) {
                    for (OrderItem item : order.getItems()) {
                        ps.setLong(1, order.getId());
                        ps.setLong(2, item.getProductId());
                        ps.setInt(3, item.getQuantity());
                        ps.setBigDecimal(4, item.getUnitPrice());
                        ps.setString(5, item.getNotes());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // Descontar stock
                for (OrderItem item : order.getItems()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
                        ps.setInt(1, item.getQuantity());
                        ps.setLong(2, item.getProductId());
                        ps.setInt(3, item.getQuantity());
                        int updated = ps.executeUpdate();
                        if (updated == 0) {
                            throw new SQLException("Stock insuficiente para producto id=" + item.getProductId());
                        }
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO stock_movements (product_id, quantity_change, reason) VALUES (?, ?, ?)")) {
                        ps.setLong(1, item.getProductId());
                        ps.setInt(2, -item.getQuantity());
                        ps.setString(3, "ORDER:" + order.getOrderNumber());
                        ps.executeUpdate();
                    }
                }

                // Registrar ingreso
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO cash_movements (type, amount, description, category, movement_date) VALUES ('INCOME', ?, ?, 'VENDAS', CURRENT_DATE)")) {
                    ps.setBigDecimal(1, order.getTotal());
                    ps.setString(2, "Pedido " + order.getOrderNumber());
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
        return order;
    }

    public void updateStatus(long orderId, String status) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE orders SET status = ? WHERE id = ?")) {
            ps.setString(1, status);
            ps.setLong(2, orderId);
            ps.executeUpdate();
        }
    }

    public List<Order> findRecent(int limit) throws SQLException {
        String sql = "SELECT * FROM orders ORDER BY created_at DESC LIMIT ?";
        List<Order> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order o = mapOrder(rs);
                    o.setItems(loadItems(c, o.getId()));
                    list.add(o);
                }
            }
        }
        return list;
    }

    public Optional<Order> findById(long id) throws SQLException {
        String sql = "SELECT * FROM orders WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order o = mapOrder(rs);
                    o.setItems(loadItems(c, o.getId()));
                    return Optional.of(o);
                }
            }
        }
        return Optional.empty();
    }

    public BigDecimal sumSalesBetween(LocalDate from, LocalDate to) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(total), 0) FROM orders
            WHERE status <> 'CANCELLED'
              AND created_at::date BETWEEN ? AND ?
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

    private List<OrderItem> loadItems(Connection c, long orderId) throws SQLException {
        String sql = """
            SELECT oi.*, p.name AS product_name, p.print_target, p.category
            FROM order_items oi
            JOIN products p ON p.id = oi.product_id
            WHERE oi.order_id = ?
            """;
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = new OrderItem();
                    item.setId(rs.getLong("id"));
                    item.setOrderId(orderId);
                    item.setProductId(rs.getLong("product_id"));
                    item.setQuantity(rs.getInt("quantity"));
                    item.setUnitPrice(rs.getBigDecimal("unit_price"));
                    item.setNotes(rs.getString("notes"));

                    Product p = new Product();
                    p.setId(item.getProductId());
                    p.setName(rs.getString("product_name"));
                    p.setPrintTarget(rs.getString("print_target"));
                    p.setCategory(rs.getString("category"));
                    item.setProduct(p);

                    items.add(item);
                }
            }
        }
        return items;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setId(rs.getLong("id"));
        o.setOrderNumber(rs.getString("order_number"));
        o.setSource(rs.getString("source"));
        o.setTableNumber(rs.getString("table_number"));
        o.setStatus(rs.getString("status"));
        o.setTotal(rs.getBigDecimal("total"));
        o.setNotes(rs.getString("notes"));
        o.setCreatedAt(rs.getObject("created_at", java.time.OffsetDateTime.class));
        return o;
    }
}
