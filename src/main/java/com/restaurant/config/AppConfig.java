package com.restaurant.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = AppConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in != null) {
                PROPS.load(in);
            }
        } catch (IOException e) {
            System.err.println("No se pudo cargar application.properties: " + e.getMessage());
        }
    }

    private AppConfig() {}

    public static String get(String key, String defaultValue) {
        return PROPS.getProperty(key, defaultValue);
    }

    public static int getInt(String key, int defaultValue) {
        String v = PROPS.getProperty(key);
        if (v == null || v.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String v = PROPS.getProperty(key);
        if (v == null || v.isBlank()) return defaultValue;
        return Boolean.parseBoolean(v.trim());
    }

    public static String dbUrl() {
        return get("db.url", "jdbc:postgresql://localhost:5432/restaurant_pos");
    }

    public static String dbUser() {
        return get("db.user", "resto");
    }

    public static String dbPassword() {
        return get("db.password", "resto123");
    }

    public static int serverPort() {
        return getInt("server.port", 8080);
    }

    public static String serverHost() {
        return get("server.host", "0.0.0.0");
    }

    public static int printDefaultPort() {
        return getInt("print.default.port", 9100);
    }
}
