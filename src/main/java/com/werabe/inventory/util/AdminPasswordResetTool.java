package com.werabe.inventory.util;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseSettings;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Non-destructive administrator password recovery utility for Apache Derby.
 *
 * <p>Safeguards:
 * <ul>
 *   <li>Refuses to run against MySQL production databases.</li>
 *   <li>Never creates, drops, truncates, or resets a database.</li>
 *   <li>Creates an online Derby backup before updating the password hash (for Embedded mode).</li>
 *   <li>Hashes the new password with {@link PasswordUtil#hashPassword(String)} (BCrypt cost 10).</li>
 *   <li>Updates only {@code password_hash} for the verified ADMIN row using parameterized SQL.</li>
 *   <li>Checks that exactly one row was updated and verifies the stored hash before committing.</li>
 *   <li>Never accepts plaintext passwords via command-line arguments and never prints passwords or hashes.</li>
 * </ul>
 */
public final class AdminPasswordResetTool {

    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String ENV_RESET_PASSWORD = "WUMS_RESET_ADMIN_PASSWORD";

    private static final int MIN_PASSWORD_LENGTH = 8;

    private AdminPasswordResetTool() {
    }

    public static void main(String[] args) {
        String username = DEFAULT_ADMIN_USERNAME;
        boolean dryRun = false;
        Path backupRootDir = null;

        for (String arg : args) {
            if ("--dry-run".equalsIgnoreCase(arg)) {
                dryRun = true;
            } else if (arg.startsWith("--username=")) {
                username = arg.substring("--username=".length()).trim();
            } else if (arg.startsWith("--backup-dir=")) {
                String dir = arg.substring("--backup-dir=".length()).trim();
                if (!dir.isEmpty()) {
                    backupRootDir = Path.of(dir).toAbsolutePath().normalize();
                }
            } else if (arg.toLowerCase().startsWith("--password")) {
                System.err.println("[ERROR] Passing plaintext passwords as command-line arguments is disabled for security.");
                System.err.println("Use the interactive prompt or set " + ENV_RESET_PASSWORD + " in the current process environment.");
                System.exit(2);
            } else {
                System.err.println("[ERROR] Unknown argument: " + arg);
                System.err.println("Usage: AdminPasswordResetTool [--username=admin] [--backup-dir=PATH] [--dry-run]");
                System.exit(2);
            }
        }

        DatabaseConnection.reloadConfig();
        DatabaseSettings settings = DatabaseConnection.getCurrentSettings();
        if (!settings.getType().isDerby()) {
            System.err.println("[ERROR] This recovery tool only supports Apache Derby databases.");
            System.err.println("Current DB_TYPE resolved to: " + settings.getType().getDisplayName());
            System.err.println("Set DB_TYPE=derby and DERBY_MODE=embedded (or run .\\reset-wums-admin.ps1).");
            System.exit(2);
        }

        Path dbDir = settings.resolveDerbyDirectory();
        if (settings.getType().isDerbyEmbedded() && (dbDir == null || !Files.isDirectory(dbDir))) {
            System.err.println("[ERROR] Derby database directory was not found: " + (dbDir != null ? dbDir : settings.getDisplayDatabaseName()));
            System.err.println("Refusing to create a new empty database during password recovery.");
            System.exit(3);
        }

        try {
            if (dryRun) {
                AdminRecord record = inspectAdminRecord(settings, username);
                System.out.println("[DRY-RUN] Derby database path : " + (dbDir != null ? dbDir : settings.getJdbcUrl()));
                System.out.println("[DRY-RUN] User ID             : " + record.userId());
                System.out.println("[DRY-RUN] Username            : " + record.username());
                System.out.println("[DRY-RUN] Role                : " + record.roleName());
                System.out.println("[DRY-RUN] Status              : " + record.status());
                System.out.println("[DRY-RUN] Inventory items     : " + record.itemCount());
                System.out.println("[DRY-RUN] Total users         : " + record.totalUsers());
                System.out.println("[DRY-RUN] No changes were made.");
                return;
            }

            String newPassword = readNewPasswordSecurely();
            ResetResult result = resetAdminPassword(settings, username, newPassword, backupRootDir, true);

            System.out.println("============================================================");
            System.out.println("  WUMS Administrator Password Recovery Completed");
            System.out.println("============================================================");
            System.out.println("  Database path     : " + (result.resolvedDbDir() != null ? result.resolvedDbDir() : settings.getDisplayDatabaseName()));
            if (result.backupPath() != null) {
                System.out.println("  Backup created    : " + result.backupPath());
            }
            System.out.println("  User ID preserved : " + result.userId());
            System.out.println("  Username preserved: " + result.username());
            System.out.println("  Role preserved    : " + result.roleName());
            System.out.println("  Rows updated      : " + result.updatedRows());
            System.out.println("  BCrypt verified   : " + result.passwordVerified());
            System.out.println("  All other users and inventory records were left untouched.");
        } catch (Exception ex) {
            String msg = (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException)
                    ? ex.getMessage()
                    : DatabaseConnection.formatDiagnosticMessage(ex, settings);
            System.err.println("[ERROR] Password recovery failed: " + msg);
            System.exit(1);
        } finally {
            DatabaseConnection.shutdownDerby(settings);
        }
    }

    /**
     * Inspects the target administrator account and database row counts without modifying data.
     */
    public static AdminRecord inspectAdminRecord(DatabaseSettings settings, String username) throws SQLException {
        requireDerbySettings(settings);
        String targetUser = requireUsername(username);
        try (Connection conn = DatabaseConnection.openConnection(settings, false)) {
            AdminRow row = findAdminRow(conn, targetUser);
            int items = countRows(conn, "items");
            int users = countRows(conn, "users");
            return new AdminRecord(row.userId(), row.username(), row.roleName(), row.status(), items, users);
        }
    }

    /**
     * Safely resets ONLY {@code password_hash} for an existing ADMIN account.
     * For Derby Embedded databases, creates a full online backup before making the update.
     */
    public static ResetResult resetAdminPassword(DatabaseSettings settings,
                                                 String username,
                                                 String newRawPassword,
                                                 Path backupRootDir,
                                                 boolean createBackup) throws SQLException, IOException {
        requireDerbySettings(settings);
        String targetUser = requireUsername(username);
        validateNewPassword(newRawPassword);

        // Step 1: Verify target exists and is ADMIN before touching anything (autoInit = false).
        AdminRow targetBefore;
        try (Connection checkConn = DatabaseConnection.openConnection(settings, false)) {
            targetBefore = findAdminRow(checkConn, targetUser);
            if (!"ADMIN".equalsIgnoreCase(targetBefore.roleName())) {
                throw new IllegalStateException("Account '" + targetUser + "' does not hold the ADMIN role (found: " + targetBefore.roleName() + ").");
            }
        }

        // Step 2: Back up embedded Derby database BEFORE modifying password_hash.
        Path backupPath = null;
        Path dbDir = settings.resolveDerbyDirectory();
        if (createBackup && settings.getType().isDerbyEmbedded() && dbDir != null && Files.isDirectory(dbDir)) {
            backupPath = DatabaseConnection.backupDerbyDatabase(settings, backupRootDir);
        }

        // Step 3: Hash with the project's existing PasswordUtil (jBCrypt cost 10).
        String newHash = PasswordUtil.hashPassword(newRawPassword);

        // Step 4: Update ONLY password_hash in a transaction, verify 1 row updated and hash checks out.
        int updatedRows;
        boolean verified = false;
        Connection conn = null;
        try {
            conn = DatabaseConnection.openConnection(settings, false);
            conn.setAutoCommit(false);

            String updateSql = "UPDATE users SET password_hash = ? WHERE user_id = ? AND username = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, newHash);
                ps.setInt(2, targetBefore.userId());
                ps.setString(3, targetBefore.username());
                updatedRows = ps.executeUpdate();
            }

            if (updatedRows != 1) {
                throw new IllegalStateException("Expected to update exactly 1 administrator row, but updated " + updatedRows + ". Transaction rolled back.");
            }

            String verifySql = "SELECT password_hash FROM users WHERE user_id = ? AND username = ?";
            try (PreparedStatement ps = conn.prepareStatement(verifySql)) {
                ps.setInt(1, targetBefore.userId());
                ps.setString(2, targetBefore.username());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        verified = PasswordUtil.verifyPassword(newRawPassword, rs.getString("password_hash"));
                    }
                }
            }

            if (!verified) {
                throw new IllegalStateException("Post-update BCrypt verification failed. Transaction rolled back.");
            }

            conn.commit();
            return new ResetResult(backupPath, updatedRows, targetBefore.userId(),
                    targetBefore.username(), targetBefore.roleName(), dbDir, true);
        } catch (SQLException | RuntimeException ex) {
            DatabaseConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private static AdminRow findAdminRow(Connection conn, String username) throws SQLException {
        String sql = """
            SELECT u.user_id, u.username, u.status, r.role_name
            FROM users u
            LEFT JOIN user_roles ur ON u.user_id = ur.user_id
            LEFT JOIN roles r ON ur.role_id = r.role_id
            WHERE u.username = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("User '" + username + "' was not found in the configured Derby database.");
                }
                return new AdminRow(
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("status"),
                        rs.getString("role_name")
                );
            }
        }
    }

    private static int countRows(Connection conn, String tableName) throws SQLException {
        String sql = switch (tableName) {
            case "items" -> "SELECT COUNT(*) FROM items";
            case "users" -> "SELECT COUNT(*) FROM users";
            default -> throw new IllegalArgumentException("Unsupported table: " + tableName);
        };
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void requireDerbySettings(DatabaseSettings settings) {
        if (settings == null || !settings.getType().isDerby()) {
            throw new IllegalArgumentException("AdminPasswordResetTool only operates on Apache Derby databases.");
        }
    }

    private static String requireUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Administrator username must not be blank.");
        }
        return username.trim();
    }

    private static void validateNewPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank() || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("New administrator password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
    }

    private static String readNewPasswordSecurely() throws IOException {
        String envPass = System.getenv(ENV_RESET_PASSWORD);
        if (envPass != null && !envPass.isEmpty()) {
            validateNewPassword(envPass);
            return envPass;
        }

        Console console = System.console();
        if (console != null) {
            char[] first = console.readPassword("Enter new password for administrator (min %d chars): ", MIN_PASSWORD_LENGTH);
            if (first == null) {
                throw new IllegalArgumentException("Password input was cancelled.");
            }
            char[] second = console.readPassword("Confirm new password: ");
            if (second == null || !Arrays.equals(first, second)) {
                Arrays.fill(first, '\0');
                if (second != null) Arrays.fill(second, '\0');
                throw new IllegalArgumentException("Password and confirmation do not match.");
            }
            String result = new String(first);
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
            validateNewPassword(result);
            return result;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            System.out.print("Enter new password for administrator (min " + MIN_PASSWORD_LENGTH + " chars): ");
            System.out.flush();
            String line = reader.readLine();
            validateNewPassword(line);
            return line;
        }
    }

    private record AdminRow(int userId, String username, String status, String roleName) {}

    public record AdminRecord(int userId, String username, String roleName, String status, int itemCount, int totalUsers) {}

    public record ResetResult(
            Path backupPath,
            int updatedRows,
            int userId,
            String username,
            String roleName,
            Path resolvedDbDir,
            boolean passwordVerified
    ) {}
}
