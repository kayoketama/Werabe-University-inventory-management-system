package com.werabe.inventory.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/**
 * Immutable JDBC configuration supporting MySQL, Apache Derby Embedded,
 * and Apache Derby Network Server without hardcoding production secrets.
 */
public final class DatabaseSettings {

    public static final String DEFAULT_MYSQL_URL =
            "jdbc:mysql://localhost:3306/werabe_inventory?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    public static final String DEFAULT_DERBY_DATABASE = "werabe_inventory";
    public static final String DEFAULT_DERBY_HOST = "localhost";
    public static final int DEFAULT_DERBY_PORT = 1527;

    private final DatabaseType type;
    private final String mysqlUrl;
    private final String derbyDatabase;
    private final String derbyHost;
    private final int derbyPort;
    private final String username;
    private final String password;
    private final boolean autoInitialize;

    public DatabaseSettings(DatabaseType type,
                            String mysqlUrl,
                            String derbyDatabase,
                            String derbyHost,
                            int derbyPort,
                            String username,
                            String password,
                            boolean autoInitialize) {
        this.type = Objects.requireNonNull(type, "Database type is required");
        this.mysqlUrl = isBlank(mysqlUrl) ? DEFAULT_MYSQL_URL : mysqlUrl.trim();
        String rawDb = isBlank(derbyDatabase) ? DEFAULT_DERBY_DATABASE : derbyDatabase.trim();
        this.derbyDatabase = normalizeDerbyDatabase(validateDerbyDatabase(rawDb));
        this.derbyHost = validateHost(isBlank(derbyHost) ? DEFAULT_DERBY_HOST : derbyHost.trim());
        this.derbyPort = validatePort(derbyPort <= 0 ? DEFAULT_DERBY_PORT : derbyPort);
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password;
        this.autoInitialize = autoInitialize;
    }

    public static DatabaseSettings fromPropertiesAndEnv(Properties props) {
        Properties safeProps = props == null ? new Properties() : props;

        String rawType = firstNonBlank(
                System.getenv("DB_TYPE"),
                System.getProperty("DB_TYPE"),
                System.getProperty("db.type"),
                safeProps.getProperty("db.type"),
                safeProps.getProperty("DB_TYPE"),
                "mysql"
        );
        String rawDerbyMode = firstNonBlank(
                System.getenv("DERBY_MODE"),
                System.getProperty("DERBY_MODE"),
                System.getProperty("derby.mode"),
                safeProps.getProperty("derby.mode"),
                safeProps.getProperty("DERBY_MODE"),
                "embedded"
        );

        DatabaseType type = DatabaseType.resolve(rawType, rawDerbyMode);

        String mysqlUrl = firstNonBlank(
                System.getenv("WERABE_DB_URL"),
                System.getProperty("WERABE_DB_URL"),
                safeProps.getProperty("db.url"),
                DEFAULT_MYSQL_URL
        );
        String derbyDatabase = firstNonBlank(
                System.getenv("DERBY_DATABASE"),
                System.getProperty("DERBY_DATABASE"),
                System.getProperty("derby.database"),
                safeProps.getProperty("derby.database"),
                safeProps.getProperty("DERBY_DATABASE"),
                DEFAULT_DERBY_DATABASE
        );
        String derbyHost = firstNonBlank(
                System.getenv("DERBY_HOST"),
                System.getProperty("DERBY_HOST"),
                System.getProperty("derby.host"),
                safeProps.getProperty("derby.host"),
                DEFAULT_DERBY_HOST
        );
        int derbyPort = parsePort(firstNonBlank(
                System.getenv("DERBY_PORT"),
                System.getProperty("DERBY_PORT"),
                System.getProperty("derby.port"),
                safeProps.getProperty("derby.port"),
                String.valueOf(DEFAULT_DERBY_PORT)
        ));

        String username;
        String password;
        if (type.isDerby()) {
            username = firstNonBlank(
                    System.getenv("DERBY_USER"),
                    System.getProperty("DERBY_USER"),
                    System.getProperty("derby.user"),
                    safeProps.getProperty("derby.user"),
                    System.getenv("WERABE_DB_USER"),
                    safeProps.getProperty("db.username"),
                    ""
            );
            password = firstNonNull(
                    System.getenv("DERBY_PASSWORD"),
                    System.getProperty("DERBY_PASSWORD"),
                    System.getProperty("derby.password"),
                    safeProps.getProperty("derby.password"),
                    System.getenv("WERABE_DB_PASSWORD"),
                    safeProps.getProperty("db.password"),
                    ""
            );
        } else {
            username = firstNonBlank(
                    System.getenv("WERABE_DB_USER"),
                    System.getProperty("WERABE_DB_USER"),
                    safeProps.getProperty("db.username"),
                    "root"
            );
            password = firstNonNull(
                    System.getenv("WERABE_DB_PASSWORD"),
                    System.getProperty("WERABE_DB_PASSWORD"),
                    safeProps.getProperty("db.password"),
                    ""
            );
        }

        if (type.isDerbyEmbedded()) {
            derbyDatabase = resolveConsistentDerbyPath(derbyDatabase);
        }

        String autoInitRaw = firstNonBlank(
                System.getenv("DERBY_AUTO_INIT"),
                System.getProperty("derby.autoInit"),
                safeProps.getProperty("derby.autoInit"),
                "true"
        );
        boolean autoInit = !"false".equalsIgnoreCase(autoInitRaw);

        return new DatabaseSettings(type, mysqlUrl, derbyDatabase, derbyHost, derbyPort, username, password, autoInit);
    }

    public static DatabaseSettings forMySql(String jdbcUrl, String username, String password) {
        return new DatabaseSettings(DatabaseType.MYSQL, jdbcUrl, DEFAULT_DERBY_DATABASE,
                DEFAULT_DERBY_HOST, DEFAULT_DERBY_PORT, username, password, false);
    }

    public static DatabaseSettings forDerbyEmbedded(String databasePath, String username, String password, boolean autoInit) {
        return new DatabaseSettings(DatabaseType.DERBY_EMBEDDED, DEFAULT_MYSQL_URL, databasePath,
                DEFAULT_DERBY_HOST, DEFAULT_DERBY_PORT, username, password, autoInit);
    }

    public static DatabaseSettings forDerbyNetwork(String host, int port, String databaseName, String username, String password, boolean autoInit) {
        return new DatabaseSettings(DatabaseType.DERBY_NETWORK, DEFAULT_MYSQL_URL, databaseName,
                host, port, username, password, autoInit);
    }

    public DatabaseType getType() {
        return type;
    }

    public String getMysqlUrl() {
        return mysqlUrl;
    }

    public String getDerbyDatabase() {
        return derbyDatabase;
    }

    public String getDerbyHost() {
        return derbyHost;
    }

    public int getDerbyPort() {
        return derbyPort;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public boolean isAutoInitialize() {
        return autoInitialize;
    }

    public String getDriverClassName() {
        return type.getDriverClassName();
    }

    public String getJdbcUrl() {
        return switch (type) {
            case MYSQL -> mysqlUrl;
            case DERBY_EMBEDDED -> "jdbc:derby:" + derbyDatabase + ";create=true";
            case DERBY_NETWORK -> "jdbc:derby://" + derbyHost + ":" + derbyPort + "/" + derbyDatabase + ";create=true";
        };
    }

    /**
     * Resolves the filesystem directory for an embedded Derby database.
     * Returns null when the configured database is not embedded or is in-memory.
     */
    public Path resolveDerbyDirectory() {
        if (!type.isDerbyEmbedded() || derbyDatabase.startsWith("memory:")) {
            return null;
        }
        return Path.of(derbyDatabase).toAbsolutePath().normalize();
    }

    /**
     * Resolves a relative Derby Embedded database name/path against the detected
     * WUMS project root so launches from the root, Maven sub-modules, or NetBeans
     * always point to the same database directory. Absolute and in-memory paths
     * are preserved unchanged.
     */
    public static String resolveConsistentDerbyPath(String rawDatabase) {
        String candidate = isBlank(rawDatabase) ? DEFAULT_DERBY_DATABASE : rawDatabase.trim();
        validateDerbyDatabase(candidate);
        String normalized = normalizeDerbyDatabase(candidate);
        if (normalized.startsWith("memory:")) {
            return normalized;
        }
        Path path = Path.of(normalized);
        if (path.isAbsolute()) {
            return normalizeDerbyDatabase(path.normalize().toString());
        }
        Path root = resolveProjectRoot();
        return normalizeDerbyDatabase(root.resolve(path).toAbsolutePath().normalize().toString());
    }

    /**
     * Finds the WUMS repository root by walking upward from the current working directory.
     * Falls back to the current working directory when no project marker is found.
     */
    public static Path resolveProjectRoot() {
        Path start = Path.of("").toAbsolutePath().normalize();
        Path cursor = start;
        for (int i = 0; i < 6 && cursor != null; i++) {
            if (isProjectRoot(cursor)) {
                return cursor;
            }
            cursor = cursor.getParent();
        }
        return start;
    }

    private static boolean isProjectRoot(Path dir) {
        boolean hasMultiModuleAndSql = Files.isDirectory(dir.resolve("werabe-inventory-parent"))
                && Files.isRegularFile(dir.resolve("database").resolve("werabe_inventory_derby.sql"));
        boolean hasPomAndDb = Files.isRegularFile(dir.resolve("pom.xml"))
                && Files.isDirectory(dir.resolve("werabe_inventory"));
        return hasMultiModuleAndSql || hasPomAndDb;
    }

    public String getDerbyShutdownUrl() {
        if (!type.isDerbyEmbedded()) {
            return null;
        }
        return "jdbc:derby:" + derbyDatabase + ";shutdown=true";
    }

    public String getCanonicalKey() {
        if (type.isDerbyEmbedded()) {
            Path resolved = resolveDerbyDirectory();
            if (resolved != null) {
                return "derby-embedded:" + resolved.toString().replace('\\', '/').toLowerCase();
            }
        }
        return type.getCode() + ":" + getJdbcUrl();
    }

    public Properties toConnectionProperties() {
        Properties props = new Properties();
        if (!username.isBlank()) {
            props.setProperty("user", username);
        }
        if (password != null && !password.isEmpty()) {
            props.setProperty("password", password);
        }
        return props;
    }

    public String getDisplayDatabaseName() {
        if (type.isDerby()) {
            try {
                Path p = Path.of(derbyDatabase);
                Path fileName = p.getFileName();
                return fileName != null ? fileName.toString() : derbyDatabase;
            } catch (Exception ignored) {
                return derbyDatabase;
            }
        }
        String withoutQuery = mysqlUrl.contains("?") ? mysqlUrl.substring(0, mysqlUrl.indexOf('?')) : mysqlUrl;
        int slash = withoutQuery.lastIndexOf('/');
        return slash >= 0 && slash < withoutQuery.length() - 1 ? withoutQuery.substring(slash + 1) : mysqlUrl;
    }

    public String getHealthCheckQuery() {
        return type.healthCheckQuery();
    }

    public Properties toPersistableProperties() {
        Properties props = new Properties();
        props.setProperty("db.type", type.toDbTypeValue());
        props.setProperty("derby.mode", type.toDerbyModeValue());
        props.setProperty("derby.database", derbyDatabase);
        props.setProperty("derby.host", derbyHost);
        props.setProperty("derby.port", String.valueOf(derbyPort));
        props.setProperty("derby.autoInit", String.valueOf(autoInitialize));
        props.setProperty("db.url", mysqlUrl);
        if (type.isDerby()) {
            props.setProperty("derby.user", username);
            props.setProperty("derby.password", password);
        } else {
            props.setProperty("db.username", username);
            props.setProperty("db.password", password);
        }
        return props;
    }

    public String toSafeSummary() {
        return type.getDisplayName() + " • database=" + getDisplayDatabaseName()
                + (type == DatabaseType.DERBY_NETWORK ? " (" + derbyHost + ":" + derbyPort + ")" : "");
    }

    private static String validateDerbyDatabase(String db) {
        if (db.contains(";") || db.contains("\n") || db.contains("\r") || db.contains("\0")) {
            throw new IllegalArgumentException("Derby database name/path must not contain ';' or control characters.");
        }
        return db;
    }

    private static String normalizeDerbyDatabase(String db) {
        if (db.startsWith("memory:")) {
            return db;
        }
        String normalized = db.replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        while (normalized.length() > 1 && normalized.endsWith("/") && !normalized.endsWith(":/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.isEmpty() ? DEFAULT_DERBY_DATABASE : normalized;
    }

    private static String validateHost(String host) {
        if (host.contains(";") || host.contains("/") || host.contains("?") || host.contains("@") || host.matches(".*\\s.*")) {
            throw new IllegalArgumentException("Invalid database host name.");
        }
        return host;
    }

    private static int validatePort(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Database port must be between 1 and 65535.");
        }
        return port;
    }

    private static int parsePort(String raw) {
        if (isBlank(raw)) {
            return DEFAULT_DERBY_PORT;
        }
        try {
            return validatePort(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid DERBY_PORT value: '" + raw + "'.");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return "";
    }

    private static String firstNonNull(String... values) {
        for (String v : values) {
            if (v != null) {
                return v;
            }
        }
        return "";
    }
}
