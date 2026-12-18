package com.werabe.inventory.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages JDBC connections for Werabe University Inventory Management System.
 * Supports MySQL (default), Apache Derby Embedded, and Apache Derby Network Server.
 */
public final class DatabaseConnection {

    private static final String[] CONFIG_FILE_CANDIDATES = {
            "src/main/resources/config/db.properties",
            "config/db.properties"
    };
    private static final Set<String> INITIALIZED_DERBY_URLS = ConcurrentHashMap.newKeySet();

    private static volatile DatabaseSettings currentSettings;

    static {
        reloadConfig();
    }

    private DatabaseConnection() {
    }

    public static synchronized void reloadConfig() {
        Properties props = loadProperties();
        currentSettings = DatabaseSettings.fromPropertiesAndEnv(props);
        INITIALIZED_DERBY_URLS.clear();
    }

    public static synchronized void configure(DatabaseSettings settings) {
        if (settings == null) {
            throw new IllegalArgumentException("Database settings must not be null.");
        }
        DatabaseSettings previous = currentSettings;
        if (previous != null && previous.getType().isDerbyEmbedded()
                && !previous.getJdbcUrl().equals(settings.getJdbcUrl())) {
            shutdownDerby(previous);
        }
        currentSettings = settings;
        INITIALIZED_DERBY_URLS.clear();
    }

    public static DatabaseSettings getCurrentSettings() {
        return currentSettings;
    }

    public static DatabaseType getActiveDatabaseType() {
        return currentSettings.getType();
    }

    public static String getActiveDatabaseName() {
        return currentSettings.getDisplayDatabaseName();
    }

    public static Connection getConnection() throws SQLException {
        return openConnection(currentSettings, true);
    }

    public static Connection openConnection(DatabaseSettings settings, boolean allowAutoInit) throws SQLException {
        loadDriver(settings.getDriverClassName());
        String url = settings.getJdbcUrl();
        Connection conn = DriverManager.getConnection(url, settings.toConnectionProperties());

        if (allowAutoInit && settings.getType().isDerby() && settings.isAutoInitialize()) {
            if (!INITIALIZED_DERBY_URLS.contains(url)) {
                try {
                    DatabaseInitializer.ensureInitialized(conn);
                    INITIALIZED_DERBY_URLS.add(url);
                } catch (SQLException ex) {
                    closeQuietly(conn);
                    throw ex;
                }
            }
        }
        return conn;
    }

    public static boolean testConnection() {
        return testConnectionDetailed().connected();
    }

    public static ConnectionTestResult testConnectionDetailed() {
        return testConnectionDetailed(currentSettings);
    }

    public static ConnectionTestResult testConnectionDetailed(DatabaseSettings settings) {
        long start = System.nanoTime();
        try (Connection conn = openConnection(settings, settings.getType().isDerby() && settings.isAutoInitialize());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(settings.getHealthCheckQuery())) {
            long latencyMs = Math.max(1L, (System.nanoTime() - start) / 1_000_000L);
            if (rs.next()) {
                return new ConnectionTestResult(
                        true,
                        settings.getType(),
                        settings.getDisplayDatabaseName(),
                        latencyMs,
                        "Connected to " + settings.getType().getDisplayName() + " (" + latencyMs + " ms)"
                );
            }
            return new ConnectionTestResult(
                    false,
                    settings.getType(),
                    settings.getDisplayDatabaseName(),
                    latencyMs,
                    "Connection check returned no result."
            );
        } catch (SQLException ex) {
            long latencyMs = Math.max(1L, (System.nanoTime() - start) / 1_000_000L);
            return new ConnectionTestResult(
                    false,
                    settings.getType(),
                    settings.getDisplayDatabaseName(),
                    latencyMs,
                    "Connection failed (" + safeSqlState(ex) + "). Verify database settings and server status."
            );
        }
    }

    public static void saveSettingsToFile(DatabaseSettings settings) throws IOException {
        Path target = Path.of("src", "main", "resources", "config", "db.properties");
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Properties props = settings.toPersistableProperties();
        try (OutputStream out = Files.newOutputStream(target)) {
            props.store(out, "Werabe University Inventory Management System - Local Database Configuration");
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
        DatabaseSettings settings = currentSettings;
        if (settings != null && settings.getType().isDerbyEmbedded()) {
            shutdownDerby(settings);
        }
    }

    public static void shutdownDerby() {
        DatabaseSettings settings = currentSettings;
        if (settings != null && settings.getType().isDerbyEmbedded()) {
            shutdownDerby(settings);
        }
    }

    public static void shutdownDerby(DatabaseSettings settings) {
        if (settings == null || !settings.getType().isDerbyEmbedded()) {
            return;
        }
        String shutdownUrl = settings.getDerbyShutdownUrl();
        if (shutdownUrl == null) {
            return;
        }
        try {
            loadDriver(DatabaseType.DERBY_EMBEDDED.getDriverClassName());
            DriverManager.getConnection(shutdownUrl, settings.toConnectionProperties()).close();
        } catch (SQLException ex) {
            // Derby signals normal database/engine shutdown with SQLState 08006 or XJ015.
            String state = ex.getSQLState();
            if (!"08006".equals(state) && !"XJ015".equals(state)) {
                // Ignore best-effort shutdown error outside normal state
            }
        } finally {
            INITIALIZED_DERBY_URLS.remove(settings.getJdbcUrl());
        }
    }

    private static void loadDriver(String driverClassName) throws SQLException {
        try {
            Class.forName(driverClassName);
        } catch (ClassNotFoundException ex) {
            throw new SQLException("JDBC driver not found on classpath: " + driverClassName, ex);
        }
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        for (String candidate : CONFIG_FILE_CANDIDATES) {
            try (InputStream fs = new FileInputStream(candidate)) {
                props.load(fs);
                return props;
            } catch (IOException ignored) {
            }
        }
        try (InputStream cp = DatabaseConnection.class.getResourceAsStream("/config/db.properties")) {
            if (cp != null) {
                props.load(cp);
            }
        } catch (IOException ignored) {
            // Fall back to environment variables and defaults
        }
        return props;
    }

    private static void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private static String safeSqlState(SQLException ex) {
        return ex.getSQLState() == null || ex.getSQLState().isBlank() ? "SQL Error" : "SQLState " + ex.getSQLState();
    }

    public record ConnectionTestResult(
            boolean connected,
            DatabaseType databaseType,
            String databaseName,
            long latencyMs,
            String message
    ) {}
}
