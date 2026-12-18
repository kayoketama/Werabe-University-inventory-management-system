package com.werabe.inventory.config;

import com.werabe.inventory.util.PasswordUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Safely creates and verifies the Apache Derby schema on startup without
 * dropping tables, truncating records, or overwriting existing user passwords.
 * Leaves MySQL databases untouched.
 */
public final class DatabaseInitializer {

    public static final List<String> REQUIRED_TABLES = List.of(
            "ROLES", "PERMISSIONS", "ROLE_PERMISSIONS", "USERS", "USER_ROLES",
            "CATEGORIES", "DEPARTMENTS", "LOCATIONS", "EMPLOYEES", "SUPPLIERS",
            "ITEMS", "PURCHASES", "PURCHASE_ITEMS", "STOCK_TRANSACTIONS", "STOCK_IN",
            "STOCK_OUT", "ISSUED_ITEMS", "RETURNED_ITEMS", "DAMAGED_ITEMS",
            "INVENTORY_REQUESTS", "REQUEST_ITEMS", "AUDIT_LOGS"
    );

    private static final String SCHEMA_RESOURCE = "/database/werabe_inventory_derby.sql";
    private static final Object INIT_LOCK = new Object();

    private static final Pattern CREATE_TABLE_PATTERN = Pattern.compile(
            "^CREATE\\s+TABLE\\s+([A-Za-z_][A-Za-z0-9_]*)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern CREATE_INDEX_PATTERN = Pattern.compile(
            "^CREATE\\s+(?:UNIQUE\\s+)?INDEX\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+ON\\s+([A-Za-z_][A-Za-z0-9_]*)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern ALTER_TABLE_ADD_CONSTRAINT_PATTERN = Pattern.compile(
            "^ALTER\\s+TABLE\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+ADD\\s+CONSTRAINT\\s+([A-Za-z_][A-Za-z0-9_]*)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Map<String, String> CORE_ROLES = new LinkedHashMap<>();
    private static final Map<String, String> CORE_PERMISSIONS = new LinkedHashMap<>();
    private static final Map<String, List<String>> ROLE_PERMISSION_MAP = new LinkedHashMap<>();

    static {
        CORE_ROLES.put("ADMIN", "Full system administration, user management, and configuration");
        CORE_ROLES.put("INVENTORY_MANAGER", "Manage inventory items, stock movements, purchases, suppliers, and reports");
        CORE_ROLES.put("DEPARTMENT_MANAGER", "Manage department inventory views, submit and approve department requests");
        CORE_ROLES.put("STAFF", "View available university inventory, submit requests, and view assigned items");

        CORE_PERMISSIONS.put("INVENTORY_VIEW", "View inventory items");
        CORE_PERMISSIONS.put("INVENTORY_WRITE", "Create, update, and delete inventory items");
        CORE_PERMISSIONS.put("STOCK_MANAGE", "Record stock in and stock out movements");
        CORE_PERMISSIONS.put("PURCHASE_MANAGE", "Manage university purchases and suppliers");
        CORE_PERMISSIONS.put("ISSUE_MANAGE", "Issue and receive returned assets");
        CORE_PERMISSIONS.put("REQUEST_SUBMIT", "Submit inventory requests");
        CORE_PERMISSIONS.put("REQUEST_APPROVE", "Approve or reject inventory requests");
        CORE_PERMISSIONS.put("REPORTS_EXPORT", "View and export PDF/CSV reports");
        CORE_PERMISSIONS.put("USER_ADMIN", "Manage users, roles, and system settings");

        ROLE_PERMISSION_MAP.put("ADMIN", List.copyOf(CORE_PERMISSIONS.keySet()));
        ROLE_PERMISSION_MAP.put("INVENTORY_MANAGER", List.of(
                "INVENTORY_VIEW", "INVENTORY_WRITE", "STOCK_MANAGE", "PURCHASE_MANAGE",
                "ISSUE_MANAGE", "REQUEST_APPROVE", "REPORTS_EXPORT"
        ));
        ROLE_PERMISSION_MAP.put("DEPARTMENT_MANAGER", List.of(
                "INVENTORY_VIEW", "REQUEST_SUBMIT", "REQUEST_APPROVE", "REPORTS_EXPORT"
        ));
        ROLE_PERMISSION_MAP.put("STAFF", List.of("INVENTORY_VIEW", "REQUEST_SUBMIT"));
    }

    private DatabaseInitializer() {
    }

    public static boolean isDerby(Connection connection) throws SQLException {
        String product = connection.getMetaData().getDatabaseProductName();
        return product != null && product.toLowerCase(Locale.ROOT).contains("derby");
    }

    public static boolean ensureInitialized(Connection connection) throws SQLException {
        if (!isDerby(connection)) {
            return false;
        }
        synchronized (INIT_LOCK) {
            boolean modified = false;
            Set<String> existingTables = listExistingTables(connection);
            List<String> missingTables = findMissingTables(existingTables);

            if (existingTables.isEmpty()) {
                // Brand-new empty Derby database: run full schema + seed script atomically.
                String sqlScript = loadDerbySchemaScript();
                executeScript(connection, sqlScript);
                modified = true;
            } else if (!missingTables.isEmpty()) {
                // Partially initialized database: create ONLY missing tables/indexes/constraints
                // without dropping tables, truncating data, or re-running existing seed inserts.
                String sqlScript = loadDerbySchemaScript();
                executeMissingDdlOnly(connection, sqlScript, existingTables);
                modified = true;
            }

            if (ensureCoreRbacSeeded(connection)) {
                modified = true;
            }

            if (bootstrapEnvAdminIfNoneExists(connection)) {
                modified = true;
            }

            return modified;
        }
    }

    public static boolean isSchemaPresent(Connection connection) throws SQLException {
        return getMissingTables(connection).isEmpty();
    }

    public static List<String> getMissingTables(Connection connection) throws SQLException {
        return findMissingTables(listExistingTables(connection));
    }

    private static List<String> findMissingTables(Set<String> existingTables) {
        List<String> missing = new ArrayList<>();
        for (String required : REQUIRED_TABLES) {
            if (!existingTables.contains(required.toUpperCase(Locale.ROOT))) {
                missing.add(required);
            }
        }
        return missing;
    }

    public static Set<String> listExistingTables(Connection connection) throws SQLException {
        Set<String> tables = new HashSet<>();
        DatabaseMetaData meta = connection.getMetaData();
        String currentSchema = safeGetSchema(connection);
        collectTables(meta, currentSchema, tables);
        if (tables.isEmpty()) {
            collectTables(meta, null, tables);
        }
        return tables;
    }

    private static void collectTables(DatabaseMetaData meta, String schema, Set<String> target) throws SQLException {
        try (ResultSet rs = meta.getTables(null, schema, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String name = rs.getString("TABLE_NAME");
                if (name != null) {
                    target.add(name.toUpperCase(Locale.ROOT));
                }
            }
        }
    }

    /**
     * Checks whether at least one user holds the ADMIN role.
     */
    public static boolean hasAdminAccount(Connection connection) throws SQLException {
        String sql = """
            SELECT COUNT(*)
            FROM user_roles ur
            JOIN roles r ON ur.role_id = r.role_id
            WHERE UPPER(r.role_name) = 'ADMIN'
            """;
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    /**
     * Safely creates an initial administrator account ONLY when no administrator exists.
     * Never overwrites an existing user or administrator password.
     */
    public static boolean ensureInitialAdminIfNoneExists(Connection connection,
                                                         String username,
                                                         String fullName,
                                                         String email,
                                                         String rawPassword) throws SQLException {
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new IllegalArgumentException("Initial administrator password must be at least 8 characters long.");
        }
        String safeUsername = (username == null || username.isBlank()) ? "admin" : username.trim();
        String safeFullName = (fullName == null || fullName.isBlank()) ? "System Administrator" : fullName.trim();
        String safeEmail = (email == null || email.isBlank()) ? "admin@wru.edu.et" : email.trim();

        synchronized (INIT_LOCK) {
            boolean previousAutoCommit = connection.getAutoCommit();
            try {
                connection.setAutoCommit(false);
                if (hasAdminAccount(connection)) {
                    connection.commit();
                    return false;
                }

                ensureCoreRbacSeededInCurrentTx(connection);
                Integer adminRoleId = findRoleId(connection, "ADMIN");
                if (adminRoleId == null) {
                    throw new SQLException("ADMIN role is missing from roles table.");
                }

                Integer existingUserId = findUserIdByUsername(connection, safeUsername);
                if (existingUserId != null) {
                    throw new IllegalStateException(
                            "Username '" + safeUsername + "' already exists. Choose a different username for initial admin setup.");
                }

                String passwordHash = PasswordUtil.hashPassword(rawPassword);
                int newUserId;
                String insertUserSql = """
                    INSERT INTO users (username, password_hash, full_name, email, phone, status)
                    VALUES (?, ?, ?, ?, '', 'Active')
                    """;
                try (PreparedStatement ps = connection.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, safeUsername);
                    ps.setString(2, passwordHash);
                    ps.setString(3, safeFullName);
                    ps.setString(4, safeEmail);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve generated ID for initial administrator.");
                        }
                        newUserId = keys.getInt(1);
                    }
                }

                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)")) {
                    ps.setInt(1, newUserId);
                    ps.setInt(2, adminRoleId);
                    ps.executeUpdate();
                }

                connection.commit();
                return true;
            } catch (SQLException | RuntimeException ex) {
                DatabaseConnection.rollbackQuietly(connection);
                throw ex;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private static boolean bootstrapEnvAdminIfNoneExists(Connection connection) throws SQLException {
        String envPass = firstNonBlank(
                System.getenv("WUMS_INIT_ADMIN_PASSWORD"),
                System.getProperty("wums.init.admin.password")
        );
        if (envPass.isEmpty()) {
            return false;
        }
        if (hasAdminAccount(connection)) {
            return false;
        }
        String envUser = firstNonBlank(
                System.getenv("WUMS_INIT_ADMIN_USERNAME"),
                System.getProperty("wums.init.admin.username"),
                "admin"
        );
        String envEmail = firstNonBlank(
                System.getenv("WUMS_INIT_ADMIN_EMAIL"),
                System.getProperty("wums.init.admin.email"),
                "admin@wru.edu.et"
        );
        return ensureInitialAdminIfNoneExists(connection, envUser, "System Administrator", envEmail, envPass);
    }

    private static boolean ensureCoreRbacSeeded(Connection connection) throws SQLException {
        boolean previousAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            boolean changed = ensureCoreRbacSeededInCurrentTx(connection);
            connection.commit();
            return changed;
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(connection);
            throw ex;
        } finally {
            try {
                connection.setAutoCommit(previousAutoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    private static boolean ensureCoreRbacSeededInCurrentTx(Connection connection) throws SQLException {
        boolean changed = false;

        for (Map.Entry<String, String> entry : CORE_ROLES.entrySet()) {
            if (findRoleId(connection, entry.getKey()) == null) {
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO roles (role_name, description) VALUES (?, ?)")) {
                    ps.setString(1, entry.getKey());
                    ps.setString(2, entry.getValue());
                    ps.executeUpdate();
                    changed = true;
                }
            }
        }

        for (Map.Entry<String, String> entry : CORE_PERMISSIONS.entrySet()) {
            if (findPermissionId(connection, entry.getKey()) == null) {
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO permissions (permission_code, description) VALUES (?, ?)")) {
                    ps.setString(1, entry.getKey());
                    ps.setString(2, entry.getValue());
                    ps.executeUpdate();
                    changed = true;
                }
            }
        }

        for (Map.Entry<String, List<String>> entry : ROLE_PERMISSION_MAP.entrySet()) {
            Integer roleId = findRoleId(connection, entry.getKey());
            if (roleId == null) {
                continue;
            }
            for (String permCode : entry.getValue()) {
                Integer permId = findPermissionId(connection, permCode);
                if (permId == null || rolePermissionExists(connection, roleId, permId)) {
                    continue;
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO role_permissions (role_id, permission_id) VALUES (?, ?)")) {
                    ps.setInt(1, roleId);
                    ps.setInt(2, permId);
                    ps.executeUpdate();
                    changed = true;
                }
            }
        }

        return changed;
    }

    private static Integer findRoleId(Connection connection, String roleName) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT role_id FROM roles WHERE UPPER(role_name) = UPPER(?)")) {
            ps.setString(1, roleName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static Integer findPermissionId(Connection connection, String permissionCode) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT permission_id FROM permissions WHERE UPPER(permission_code) = UPPER(?)")) {
            ps.setString(1, permissionCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static boolean rolePermissionExists(Connection connection, int roleId, int permissionId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT 1 FROM role_permissions WHERE role_id = ? AND permission_id = ?")) {
            ps.setInt(1, roleId);
            ps.setInt(2, permissionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Integer findUserIdByUsername(Connection connection, String username) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT user_id FROM users WHERE UPPER(username) = UPPER(?)")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static String safeGetSchema(Connection connection) {
        try {
            return connection.getSchema();
        } catch (SQLException | AbstractMethodError ignored) {
            return null;
        }
    }

    private static void executeScript(Connection connection, String script) throws SQLException {
        List<String> statements = splitSqlStatements(script);
        boolean previousAutoCommit = connection.getAutoCommit();
        int statementIndex = 0;
        String currentLabel = "start";
        try {
            connection.setAutoCommit(false);
            try (Statement stmt = connection.createStatement()) {
                for (String sql : statements) {
                    statementIndex++;
                    currentLabel = safeStatementLabel(sql);
                    stmt.execute(sql);
                }
            }
            connection.commit();
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(connection);
            throw new SQLException(
                    "Derby initialization failed at statement #" + statementIndex
                            + " (" + currentLabel + ") [SQLState " + ex.getSQLState() + "]: " + ex.getMessage(),
                    ex.getSQLState(),
                    ex.getErrorCode(),
                    ex
            );
        } finally {
            try {
                connection.setAutoCommit(previousAutoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    private static String safeStatementLabel(String sql) {
        String compact = sql.replaceAll("\\s+", " ").trim();
        String[] tokens = compact.split(" ");
        if (tokens.length >= 3) {
            return tokens[0] + " " + tokens[1] + " " + tokens[2];
        }
        return compact.length() > 60 ? compact.substring(0, 60) : compact;
    }

    private static void executeMissingDdlOnly(Connection connection, String script, Set<String> existingTables) throws SQLException {
        List<String> statements = splitSqlStatements(script);
        boolean previousAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            try (Statement stmt = connection.createStatement()) {
                for (String sql : statements) {
                    Matcher tableMatcher = CREATE_TABLE_PATTERN.matcher(sql);
                    if (tableMatcher.find()) {
                        String table = tableMatcher.group(1).toUpperCase(Locale.ROOT);
                        if (!existingTables.contains(table)) {
                            stmt.execute(sql);
                            existingTables.add(table);
                        }
                        continue;
                    }

                    Matcher indexMatcher = CREATE_INDEX_PATTERN.matcher(sql);
                    if (indexMatcher.find()) {
                        String indexName = indexMatcher.group(1).toUpperCase(Locale.ROOT);
                        String tableName = indexMatcher.group(2).toUpperCase(Locale.ROOT);
                        if (existingTables.contains(tableName) && !indexExists(connection, tableName, indexName)) {
                            stmt.execute(sql);
                        }
                        continue;
                    }

                    Matcher constraintMatcher = ALTER_TABLE_ADD_CONSTRAINT_PATTERN.matcher(sql);
                    if (constraintMatcher.find()) {
                        String tableName = constraintMatcher.group(1).toUpperCase(Locale.ROOT);
                        String constraintName = constraintMatcher.group(2).toUpperCase(Locale.ROOT);
                        if (existingTables.contains(tableName) && !constraintExists(connection, constraintName)) {
                            stmt.execute(sql);
                        }
                    }
                }
            }
            connection.commit();
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(connection);
            throw ex;
        } finally {
            try {
                connection.setAutoCommit(previousAutoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    private static boolean indexExists(Connection connection, String tableName, String indexName) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        String schema = safeGetSchema(connection);
        try (ResultSet rs = meta.getIndexInfo(null, schema, tableName, false, false)) {
            while (rs.next()) {
                String existing = rs.getString("INDEX_NAME");
                if (existing != null && existing.equalsIgnoreCase(indexName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean constraintExists(Connection connection, String constraintName) throws SQLException {
        String sql = "SELECT 1 FROM SYS.SYSCONSTRAINTS WHERE UPPER(CONSTRAINTNAME) = UPPER(?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, constraintName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ignored) {
            return false;
        }
    }

    public static List<String> splitSqlStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        int len = script.length();

        for (int i = 0; i < len; i++) {
            char c = script.charAt(i);
            char next = (i + 1 < len) ? script.charAt(i + 1) : '\0';

            if (!inSingleQuote && c == '-' && next == '-') {
                while (i < len && script.charAt(i) != '\n') {
                    i++;
                }
                current.append('\n');
                continue;
            }

            if (c == '\'') {
                current.append(c);
                if (inSingleQuote && next == '\'') {
                    current.append(next);
                    i++;
                } else {
                    inSingleQuote = !inSingleQuote;
                }
                continue;
            }

            if (!inSingleQuote && c == ';') {
                String sql = current.toString().trim();
                if (!sql.isEmpty()) {
                    statements.add(sql);
                }
                current.setLength(0);
                continue;
            }

            current.append(c);
        }

        String trailing = current.toString().trim();
        if (!trailing.isEmpty()) {
            statements.add(trailing);
        }
        return statements;
    }

    private static String loadDerbySchemaScript() throws SQLException {
        try (InputStream cp = DatabaseInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (cp != null) {
                return new String(cp.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            throw new SQLException("Failed to read Derby schema from classpath.", ex);
        }

        Path[] fallbacks = {
                Path.of("database", "werabe_inventory_derby.sql"),
                Path.of("..", "database", "werabe_inventory_derby.sql"),
                Path.of("..", "..", "database", "werabe_inventory_derby.sql")
        };
        for (Path path : fallbacks) {
            if (Files.isRegularFile(path)) {
                try {
                    return Files.readString(path, StandardCharsets.UTF_8);
                } catch (IOException ex) {
                    throw new SQLException("Failed to read Derby schema from " + path + ".", ex);
                }
            }
        }

        throw new SQLException("Could not locate Apache Derby schema file (werabe_inventory_derby.sql).");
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
