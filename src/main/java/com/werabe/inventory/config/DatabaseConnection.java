package com.werabe.inventory.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
    private static final DateTimeFormatter BACKUP_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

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
                && !previous.getCanonicalKey().equals(settings.getCanonicalKey())) {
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
        String cacheKey = settings.getCanonicalKey();
        Connection conn;
        try {
            conn = DriverManager.getConnection(url, settings.toConnectionProperties());
        } catch (SQLException ex) {
            throw wrapDerbyConnectionError(settings, ex);
        }

        if (allowAutoInit && settings.getType().isDerby() && settings.isAutoInitialize()) {
            if (!INITIALIZED_DERBY_URLS.contains(cacheKey)) {
                try {
                    DatabaseInitializer.ensureInitialized(conn);
                    INITIALIZED_DERBY_URLS.add(cacheKey);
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
                    formatDiagnosticMessage(ex, settings)
            );
        }
    }

    public static void saveSettingsToFile(DatabaseSettings settings) throws IOException {
        Path root = DatabaseSettings.resolveProjectRoot();
        Path target = root.resolve("src").resolve("main").resolve("resources").resolve("config").resolve("db.properties");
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

    /**
     * Creates a non-destructive online backup of an embedded Derby database
     * using Derby's built-in SYSCS_UTIL.SYSCS_BACKUP_DATABASE procedure.
     */
    public static Path backupDerbyDatabase(DatabaseSettings settings, Path backupRootDir) throws SQLException, IOException {
        if (settings == null || !settings.getType().isDerbyEmbedded()) {
            throw new IllegalArgumentException("Online Derby backup requires Apache Derby Embedded mode.");
        }
        Path dbDir = settings.resolveDerbyDirectory();
        if (dbDir == null || !Files.isDirectory(dbDir)) {
            throw new IOException("Derby database directory does not exist yet: " + settings.getDisplayDatabaseName());
        }
        Path targetRoot = backupRootDir != null
                ? backupRootDir.toAbsolutePath().normalize()
                : dbDir.getParent().resolve("werabe_inventory_backups");
        String backupFolderName = settings.getDisplayDatabaseName() + "_backup_" + LocalDateTime.now().format(BACKUP_TS);
        Path backupPath = targetRoot.resolve(backupFolderName);
        Files.createDirectories(targetRoot);

        try (Connection conn = openConnection(settings, false);
             CallableStatement cs = conn.prepareCall("CALL SYSCS_UTIL.SYSCS_BACKUP_DATABASE(?)")) {
            cs.setString(1, backupPath.toString());
            cs.execute();
        }
        return backupPath;
    }

    public static void closeQuietly() {
        DatabaseSettings settings = currentSettings;
        if (settings != null && settings.getType().isDerbyEmbedded()) {
            shutdownDerby(settings);
            shutdownDerbyEngine();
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
            // Derby signals normal database shutdown with 08006, engine shutdown with XJ015,
            // and nonexistent database with XJ004.
            String state = ex.getSQLState();
            if (!"08006".equals(state) && !"XJ015".equals(state) && !"XJ004".equals(state)) {
                System.err.println("[WUMS] Derby shutdown warning (" + safeSqlState(ex) + "): " + sanitizeMessage(ex.getMessage()));
            }
        } finally {
            INITIALIZED_DERBY_URLS.remove(settings.getCanonicalKey());
        }
    }

    public static void shutdownDerbyEngine() {
        try {
            loadDriver(DatabaseType.DERBY_EMBEDDED.getDriverClassName());
            DriverManager.getConnection("jdbc:derby:;shutdown=true").close();
        } catch (SQLException ex) {
            String state = ex.getSQLState();
            if (!"XJ015".equals(state) && !"08006".equals(state)) {
                System.err.println("[WUMS] Derby engine shutdown warning (" + safeSqlState(ex) + "): " + sanitizeMessage(ex.getMessage()));
            }
        }
    }

    public static boolean isDevMode() {
        String env = System.getenv("WUMS_DEV_MODE");
        if (env != null && !env.isBlank()) {
            return "true".equalsIgnoreCase(env.trim()) || "1".equals(env.trim());
        }
        String prop = System.getProperty("wums.dev");
        if (prop != null && !prop.isBlank()) {
            return "true".equalsIgnoreCase(prop.trim()) || "1".equals(prop.trim());
        }
        // Embedded Derby is used strictly as a local development/learning database.
        DatabaseSettings s = currentSettings;
        return s != null && s.getType().isDerby();
    }

    public static String formatDiagnosticMessage(Throwable ex) {
        return formatDiagnosticMessage(ex, currentSettings);
    }

    public static String formatDiagnosticMessage(Throwable ex, DatabaseSettings settings) {
        String engine = settings != null ? settings.getType().getDisplayName() : "database";
        String dbName = settings != null ? settings.getDisplayDatabaseName() : "";

        SQLException sqlEx = findSqlException(ex);
        if (sqlEx != null) {
            String state = sqlEx.getSQLState() != null ? sqlEx.getSQLState() : "";
            String hint = switch (state) {
                case "XSDB6", "XJ040" -> "The Derby database '" + dbName
                        + "' is locked by another process (for example, Apache NetBeans Services tab or another running WUMS window). Close the other connection and retry.";
                case "42X05" -> "A required table is missing in '" + dbName + "'. Verify DERBY_AUTO_INIT=true and inspect schema initialization.";
                case "XJ004" -> "Derby database '" + dbName + "' was not found at the configured path.";
                case "08001", "08S01" -> "Could not connect to " + engine + " (" + dbName + "). Check server status, host, port, and database path.";
                case "28000", "08004" -> "Authentication to " + engine + " failed. Verify DB username/password settings.";
                default -> engine + " error (" + safeSqlState(sqlEx) + ").";
            };
            if (isDevMode()) {
                String detail = sanitizeMessage(deepestCauseMessage(sqlEx));
                return hint + (detail.isBlank() ? "" : " Details: " + detail);
            }
            return hint;
        }

        String raw = sanitizeMessage(ex != null ? ex.getMessage() : "Unknown database error.");
        return isDevMode() && !raw.isBlank()
                ? "Unable to connect to " + engine + ". Details: " + raw
                : "Unable to connect to " + engine + ". Verify database settings.";
    }

    private static SQLException wrapDerbyConnectionError(DatabaseSettings settings, SQLException ex) {
        if (settings.getType().isDerbyEmbedded()) {
            Path resolved = settings.resolveDerbyDirectory();
            String pathInfo = resolved != null ? " (path: " + resolved + ")" : "";
            SQLException next = ex.getNextException();
            String nextInfo = next != null ? " -> " + next.getSQLState() + ": " + sanitizeMessage(next.getMessage()) : "";
            SQLException wrapped = new SQLException(
                    "Failed to open Derby Embedded database '" + settings.getDisplayDatabaseName() + "'" + pathInfo + ": "
                            + sanitizeMessage(ex.getMessage()) + nextInfo,
                    next != null && next.getSQLState() != null ? next.getSQLState() : ex.getSQLState(),
                    ex.getErrorCode(),
                    ex
            );
            return wrapped;
        }
        return ex;
    }

    private static SQLException findSqlException(Throwable ex) {
        Throwable cursor = ex;
        while (cursor != null) {
            if (cursor instanceof SQLException se) {
                return se;
            }
            cursor = cursor.getCause();
        }
        return null;
    }

    private static String deepestCauseMessage(SQLException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        SQLException next = ex.getNextException();
        if (next != null && next.getMessage() != null && !next.getMessage().isBlank()) {
            return msg + " | " + next.getSQLState() + ": " + next.getMessage();
        }
        return msg;
    }

    private static String sanitizeMessage(String message) {
        if (message == null) {
            return "";
        }
        return message.replaceAll("(?i)(password|bootPassword)\\s*=\\s*[^;\\s]+", "$1=***").trim();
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
        Path root = DatabaseSettings.resolveProjectRoot();
        Path[] rootCandidates = {
                root.resolve("src").resolve("main").resolve("resources").resolve("config").resolve("db.properties"),
                root.resolve("config").resolve("db.properties")
        };
        for (Path candidate : rootCandidates) {
            if (Files.isRegularFile(candidate)) {
                try (InputStream fs = Files.newInputStream(candidate)) {
                    props.load(fs);
                    return props;
                } catch (IOException ignored) {
                }
            }
        }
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
