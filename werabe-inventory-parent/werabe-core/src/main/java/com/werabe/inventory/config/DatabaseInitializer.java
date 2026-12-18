package com.werabe.inventory.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Automatically creates and seeds the Apache Derby schema on first startup
 * when connected to an empty Derby database. Leaves MySQL databases untouched.
 */
public final class DatabaseInitializer {

    private static final String SCHEMA_RESOURCE = "/database/werabe_inventory_derby.sql";
    private static final Object INIT_LOCK = new Object();

    private DatabaseInitializer() {
    }

    public static boolean isDerby(Connection connection) throws SQLException {
        String product = connection.getMetaData().getDatabaseProductName();
        return product != null && product.toLowerCase().contains("derby");
    }

    public static boolean ensureInitialized(ConnectionProvider provider) throws SQLException {
        try (Connection conn = provider.getConnection()) {
            return ensureInitialized(conn);
        }
    }

    public static boolean ensureInitialized(Connection connection) throws SQLException {
        if (!isDerby(connection)) {
            return false;
        }
        synchronized (INIT_LOCK) {
            if (isSchemaPresent(connection)) {
                return false;
            }
            String sqlScript = loadDerbySchemaScript();
            executeScript(connection, sqlScript);
            return true;
        }
    }

    public static boolean isSchemaPresent(Connection connection) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        String currentSchema = safeGetSchema(connection);
        if (tableExists(meta, currentSchema, "ROLES") || tableExists(meta, currentSchema, "roles")) {
            return true;
        }
        return tableExists(meta, null, "ROLES") || tableExists(meta, null, "roles");
    }

    private static String safeGetSchema(Connection connection) {
        try {
            return connection.getSchema();
        } catch (SQLException | AbstractMethodError ignored) {
            return null;
        }
    }

    private static boolean tableExists(DatabaseMetaData meta, String schema, String tableName) throws SQLException {
        try (ResultSet rs = meta.getTables(null, schema, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private static void executeScript(Connection connection, String script) throws SQLException {
        List<String> statements = splitSqlStatements(script);
        boolean previousAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            try (Statement stmt = connection.createStatement()) {
                for (String sql : statements) {
                    stmt.execute(sql);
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
}
