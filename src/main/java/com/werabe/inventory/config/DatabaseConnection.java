package com.werabe.inventory.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC connections to the Werabe University MySQL database.
 * Reads configuration from environment variables first, then config/db.properties.
 */
public final class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/werabe_inventory?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static String jdbcUrl;
    private static String username;
    private static String password;

    static {
        loadConfig();
    }

    private DatabaseConnection() {
    }

    private static void loadConfig() {
        Properties props = new Properties();
        try (InputStream fs = new FileInputStream("src/main/resources/config/db.properties")) {
            props.load(fs);
        } catch (IOException ignored) {
            try (InputStream cp = DatabaseConnection.class.getResourceAsStream("/config/db.properties")) {
                if (cp != null) {
                    props.load(cp);
                }
            } catch (IOException ignored2) {
                // Fallback to environment variables
            }
        }

        jdbcUrl = firstNonBlank(System.getenv("WERABE_DB_URL"), props.getProperty("db.url"), DEFAULT_URL);
        username = firstNonBlank(System.getenv("WERABE_DB_USER"), props.getProperty("db.username"), "root");
        password = firstNonBlank(System.getenv("WERABE_DB_PASSWORD"), props.getProperty("db.password"), "");
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    public static void closeQuietly() {
        // Connections are short-lived per DAO operation using try-with-resources
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return "";
    }
}
