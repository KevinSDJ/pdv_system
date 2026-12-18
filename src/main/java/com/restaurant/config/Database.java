package com.restaurant.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public final class Database {

    private static HikariDataSource dataSource;

    private Database() {}

    public static synchronized void init() {
        if (dataSource != null) return;

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(AppConfig.dbUrl());
        config.setUsername(AppConfig.dbUser());
        config.setPassword(AppConfig.dbPassword());
        config.setMaximumPoolSize(AppConfig.getInt("db.pool.size", 10));
        config.setPoolName("RestaurantPool");
        config.setAutoCommit(true);
        config.addDataSourceProperty("ApplicationName", "RestaurantPOS");

        dataSource = new HikariDataSource(config);
        System.out.println("[DB] Pool HikariCP iniciado -> " + AppConfig.dbUrl());
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            init();
        }
        return dataSource.getConnection();
    }

    public static void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
            System.out.println("[DB] Pool cerrado");
        }
    }

    public static boolean testConnection() {
        try (Connection c = getConnection()) {
            return c.isValid(3);
        } catch (SQLException e) {
            System.err.println("[DB] Error de conexión: " + e.getMessage());
            return false;
        }
    }
}
