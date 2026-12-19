package com.werabe.inventory;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseInitializer;
import com.werabe.inventory.config.DatabaseSettings;
import com.werabe.inventory.config.DatabaseType;
import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.dao.AuditLogDAO;
import com.werabe.inventory.dao.CategoryDAO;
import com.werabe.inventory.dao.DamagedItemDAO;
import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.dao.EmployeeDAO;
import com.werabe.inventory.dao.IssueDAO;
import com.werabe.inventory.dao.ItemDAO;
import com.werabe.inventory.dao.PurchaseDAO;
import com.werabe.inventory.dao.ReportDAO;
import com.werabe.inventory.dao.RequestDAO;
import com.werabe.inventory.dao.ReturnDAO;
import com.werabe.inventory.dao.StockDAO;
import com.werabe.inventory.dao.SupplierDAO;
import com.werabe.inventory.dao.UserDAO;
import com.werabe.inventory.model.DamagedItem;
import com.werabe.inventory.model.DashboardMetrics;
import com.werabe.inventory.model.IssuedItem;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.service.ReportService;
import com.werabe.inventory.util.AdminPasswordResetTool;
import com.werabe.inventory.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Health-check, schema safety, authentication, RBAC, module smoke, backup,
 * and clean shutdown tests for the JavaFX desktop application on Apache Derby Embedded.
 * Uses an isolated @TempDir so the local ./werabe_inventory database is never touched.
 */
class DerbyDesktopHealthAndAuthTest {

    @TempDir
    Path tempDir;

    private DatabaseSettings activeSettings;

    @AfterEach
    void tearDown() {
        SessionManager.clearSession();
        if (activeSettings != null) {
            DatabaseConnection.shutdownDerby(activeSettings);
            activeSettings = null;
        }
        DatabaseConnection.reloadConfig();
    }

    private DatabaseSettings bootTempDerby(String name) {
        String dbPath = tempDir.resolve(name).toString();
        activeSettings = DatabaseSettings.forDerbyEmbedded(dbPath, "", "", true);
        DatabaseConnection.configure(activeSettings);
        return activeSettings;
    }

    @Test
    void testDerbyHealthCheckAllTablesAndIdempotency() throws Exception {
        DatabaseSettings settings = bootTempDerby("health_check_db");

        DatabaseConnection.ConnectionTestResult health = DatabaseConnection.testConnectionDetailed(settings);
        assertTrue(health.connected(), health.message());
        assertEquals(DatabaseType.DERBY_EMBEDDED, health.databaseType());

        try (Connection conn = DatabaseConnection.getConnection()) {
            assertTrue(DatabaseInitializer.isDerby(conn));
            List<String> missing = DatabaseInitializer.getMissingTables(conn);
            assertTrue(missing.isEmpty(), "Missing Derby tables: " + missing);
            assertTrue(DatabaseInitializer.isSchemaPresent(conn));
            assertTrue(DatabaseInitializer.hasAdminAccount(conn));

            // Verify inventory_requests foreign keys referencing users share the same delete rule
            java.sql.DatabaseMetaData meta = conn.getMetaData();
            int fkUsersOnReq = 0;
            java.util.Set<Short> deleteRules = new java.util.HashSet<>();
            try (java.sql.ResultSet rs = meta.getImportedKeys(null, null, "INVENTORY_REQUESTS")) {
                while (rs.next()) {
                    if ("USERS".equalsIgnoreCase(rs.getString("PKTABLE_NAME"))) {
                        fkUsersOnReq++;
                        deleteRules.add(rs.getShort("DELETE_RULE"));
                    }
                }
            }
            assertEquals(2, fkUsersOnReq, "Expected both requester_id and approved_by FKs on INVENTORY_REQUESTS -> USERS");
            assertEquals(1, deleteRules.size(), "Both INVENTORY_REQUESTS -> USERS foreign keys must share the same delete rule");

            // Re-running initialization must preserve existing data and be a no-op
            assertFalse(DatabaseInitializer.ensureInitialized(conn),
                    "Repeated initialization must not modify an already initialized Derby database");
        }

        // Verify Windows/relative path normalization keeps canonical cache keys identical
        DatabaseSettings relA = DatabaseSettings.forDerbyEmbedded("./werabe_inventory", "", "", true);
        DatabaseSettings relB = DatabaseSettings.forDerbyEmbedded("werabe_inventory", "", "", true);
        assertEquals(relA.getJdbcUrl(), relB.getJdbcUrl());
        assertEquals(relA.getCanonicalKey(), relB.getCanonicalKey());
    }

    @Test
    void testInitialAdminCreationNeverOverwritesExistingPassword() throws Exception {
        bootTempDerby("admin_bootstrap_db");
        UserDAO userDAO = new UserDAO();

        // When an admin already exists, ensureInitialAdminIfNoneExists must NOT overwrite it
        User existingAdmin = userDAO.findByUsername("admin").orElseThrow();
        String originalHash = existingAdmin.getPasswordHash();
        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean created = DatabaseInitializer.ensureInitialAdminIfNoneExists(
                    conn, "admin", "Other Admin", "other@wru.edu.et", "ShouldNotApply@2026");
            assertFalse(created, "Must not overwrite or duplicate an existing administrator");
        }
        assertEquals(originalHash, userDAO.findByUsername("admin").orElseThrow().getPasswordHash());

        // Simulate a database with zero ADMIN role assignments (without dropping tables)
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM user_roles WHERE role_id = (SELECT role_id FROM roles WHERE role_name = 'ADMIN')");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            assertFalse(DatabaseInitializer.hasAdminAccount(conn));
            String chosenPass = "FirstRunAdmin@2026";
            boolean created = DatabaseInitializer.ensureInitialAdminIfNoneExists(
                    conn, "wums_admin", "WUMS First Admin", "wums.admin@wru.edu.et", chosenPass);
            assertTrue(created);
            assertTrue(DatabaseInitializer.hasAdminAccount(conn));

            User createdUser = userDAO.findByUsername("wums_admin").orElseThrow();
            assertNotEquals(chosenPass, createdUser.getPasswordHash(), "Password must be BCrypt hashed");
            assertTrue(PasswordUtil.verifyPassword(chosenPass, createdUser.getPasswordHash()));
            assertEquals("ADMIN", createdUser.getRoleName());
        }
    }

    @Test
    void testAuthenticationRbacDashboardAndModulesWorkOnDerby() throws Exception {
        bootTempDerby("auth_and_modules_db");
        UserDAO userDAO = new UserDAO();
        AuthenticationService authService = new AuthenticationService();
        AuditLogDAO auditLogDAO = new AuditLogDAO();

        // Verify seeded admin lookup & role/permission lookup WITHOUT modifying its password
        User admin = userDAO.findByUsername("admin").orElseThrow();
        String seededAdminHash = admin.getPasswordHash();
        assertEquals("ADMIN", admin.getRoleName());
        assertEquals("Active", admin.getStatus());
        Set<String> perms = userDAO.findPermissionsByUserId(admin.getUserId());
        assertTrue(perms.contains("INVENTORY_VIEW"));
        assertTrue(perms.contains("USER_ADMIN"));

        // Test full login/audit flow using a separate temporary test user (seeded admin hash untouched)
        User testUser = new User();
        testUser.setUsername("derby_test_admin");
        testUser.setFullName("Derby Test Admin");
        testUser.setEmail("derby.test@wru.edu.et");
        testUser.setDepartmentId(1);
        testUser.setStatus("Active");
        String testPass = "VerifyLogin@2026";
        authService.createUser(testUser, testPass, "ADMIN");

        User signedIn = authService.login("derby_test_admin", testPass);
        assertEquals("ADMIN", signedIn.getRoleName());
        assertTrue(SessionManager.isAuthenticated());
        assertTrue(SessionManager.hasRole("ADMIN"));
        assertTrue(SessionManager.hasPermission("USER_ADMIN"));

        assertThrows(IllegalArgumentException.class,
                () -> authService.login("derby_test_admin", "WrongPassword!"));

        // Confirm seeded admin password hash was never modified
        assertEquals(seededAdminHash, userDAO.findByUsername("admin").orElseThrow().getPasswordHash());

        // Verify all primary modules can query Derby without SQL errors
        assertFalse(new CategoryDAO().findAll().isEmpty());
        assertFalse(new DepartmentDAO().findAll().isEmpty());
        assertFalse(new EmployeeDAO().findAll().isEmpty());
        assertFalse(new SupplierDAO().findAll().isEmpty());
        assertFalse(new ItemDAO().findAll().isEmpty());
        assertFalse(new PurchaseDAO().findAll().isEmpty());
        assertFalse(new StockDAO().findAllTransactions().isEmpty());
        assertFalse(new IssueDAO().findAll().isEmpty());
        assertFalse(new ReturnDAO().findAll().isEmpty());
        assertFalse(new RequestDAO().findAll().isEmpty());
        assertFalse(auditLogDAO.findByDateRange(null, null).isEmpty());

        // Verify CRUD + generated total_value on ItemDAO
        ItemDAO itemDAO = new ItemDAO();
        com.werabe.inventory.model.Item tempItem = new com.werabe.inventory.model.Item();
        tempItem.setItemCode("WRU-TEST-999");
        tempItem.setItemName("Derby Verification Unit");
        tempItem.setCategoryId(1);
        tempItem.setDescription("Temporary CRUD test item");
        tempItem.setQuantity(4);
        tempItem.setUnit("Unit");
        tempItem.setUnitPrice(new BigDecimal("250.00"));
        tempItem.setMinStockLevel(2);
        tempItem.setMaxStockLevel(20);
        tempItem.setLocation("Main Store");
        tempItem.setDepartmentId(1);
        tempItem.setSupplierId(1);
        tempItem.setCondition("New");
        tempItem.setStatus("Available");
        tempItem.setDateAdded(LocalDate.now());
        int createdItemId = itemDAO.insert(tempItem);
        assertTrue(createdItemId > 0);
        assertEquals(0, new BigDecimal("1000.00").compareTo(itemDAO.findById(createdItemId).orElseThrow().getTotalValue()));
        itemDAO.delete(createdItemId);
        assertTrue(itemDAO.findById(createdItemId).isEmpty());

        // Verify transactional operations & rollback
        StockDAO stockDAO = new StockDAO();
        int startQty = itemDAO.findById(1).orElseThrow().getQuantity();
        stockDAO.recordStockIn(1, 3, 1, "DESK-IN-01", LocalDate.now(), "Store Officer", admin.getUserId(), "Test");
        assertEquals(startQty + 3, itemDAO.findById(1).orElseThrow().getQuantity());
        assertThrows(IllegalStateException.class,
                () -> stockDAO.recordStockOut(1, startQty + 999, 1, "Req", "App",
                        LocalDate.now(), "Rollback test", admin.getUserId(), "DESK-OUT-FAIL", "Oversized"));
        assertEquals(startQty + 3, itemDAO.findById(1).orElseThrow().getQuantity());

        IssuedItem issue = new IssuedItem();
        issue.setItemId(1);
        issue.setEmployeeId(1);
        issue.setDepartmentId(1);
        issue.setQuantity(1);
        issue.setIssueDate(LocalDate.now());
        issue.setIssuedBy(admin.getUserId());
        assertTrue(new IssueDAO().issueItemAtomic(issue) > 0);

        DamagedItem dmg = new DamagedItem();
        dmg.setItemId(1);
        dmg.setQuantity(1);
        dmg.setDamageType("Physical");
        dmg.setDescription("Test scratch");
        dmg.setReportedBy("Lab Tech");
        dmg.setDate(LocalDate.now());
        dmg.setEstimatedLoss(new BigDecimal("100.00"));
        dmg.setActionTaken("Pending Review");
        new DamagedItemDAO().recordDamageAtomic(dmg, admin.getUserId());

        // Verify dashboard & report generation
        DashboardMetrics metrics = new ReportDAO().loadDashboardMetrics();
        assertTrue(metrics.getTotalItems() >= 10);
        assertFalse(new ReportService().generateReport("Complete Inventory Report").rows().isEmpty());
    }

    @Test
    void testBackupAndCleanShutdownAllowImmediateReopen() throws Exception {
        DatabaseSettings settings = bootTempDerby("backup_shutdown_db");
        assertTrue(DatabaseConnection.testConnectionDetailed(settings).connected());

        Path backupDir = tempDir.resolve("backups");
        Path backupPath = DatabaseConnection.backupDerbyDatabase(settings, backupDir);
        assertTrue(Files.isDirectory(backupPath), "Backup directory should be created: " + backupPath);

        // Shut down cleanly and verify immediate reopen succeeds without lock errors
        DatabaseConnection.shutdownDerby(settings);
        DatabaseConnection.ConnectionTestResult reopened = DatabaseConnection.testConnectionDetailed(settings);
        assertTrue(reopened.connected(), "Reopening after clean shutdown should succeed: " + reopened.message());
    }

    @Test
    void testAdminPasswordResetPreservesDataAndVerifiesLogin() throws Exception {
        DatabaseSettings settings = bootTempDerby("admin_reset_db");
        assertTrue(DatabaseConnection.testConnectionDetailed(settings).connected());

        UserDAO userDAO = new UserDAO();
        ItemDAO itemDAO = new ItemDAO();
        AuthenticationService authService = new AuthenticationService();

        User adminBefore = userDAO.findByUsername("admin").orElseThrow();
        User otherUserBefore = userDAO.findByUsername("inv_manager").orElseThrow();
        int itemCountBefore = itemDAO.findAll().size();
        int userCountBefore = userDAO.findAll().size();

        String newPass = System.getProperty("wums.test.reset.password", "RecoveredAdmin#2026");
        Path backupDir = tempDir.resolve("reset_backups");

        // Dry-run inspection must succeed without changing the stored hash
        AdminPasswordResetTool.AdminRecord record = AdminPasswordResetTool.inspectAdminRecord(settings, "admin");
        assertEquals(adminBefore.getUserId(), record.userId());
        assertEquals("ADMIN", record.roleName());
        assertEquals(itemCountBefore, record.itemCount());
        assertEquals(userCountBefore, record.totalUsers());
        assertEquals(adminBefore.getPasswordHash(), userDAO.findByUsername("admin").orElseThrow().getPasswordHash());

        // Reject resetting a non-ADMIN account and non-existent user
        assertThrows(IllegalStateException.class,
                () -> AdminPasswordResetTool.resetAdminPassword(settings, "inv_manager", newPass, backupDir, false));
        assertThrows(IllegalStateException.class,
                () -> AdminPasswordResetTool.resetAdminPassword(settings, "missing_user", newPass, backupDir, false));

        // Reset ONLY admin password_hash with backup enabled
        AdminPasswordResetTool.ResetResult result =
                AdminPasswordResetTool.resetAdminPassword(settings, "admin", newPass, backupDir, true);
        assertEquals(1, result.updatedRows());
        assertEquals(adminBefore.getUserId(), result.userId());
        assertEquals("admin", result.username());
        assertEquals("ADMIN", result.roleName());
        assertTrue(result.passwordVerified());
        assertTrue(Files.isDirectory(result.backupPath()), "Online backup must be created before update");

        // Confirm identity, role, other users, and inventory records are preserved
        User adminAfter = userDAO.findByUsername("admin").orElseThrow();
        assertEquals(adminBefore.getUserId(), adminAfter.getUserId());
        assertEquals("admin", adminAfter.getUsername());
        assertEquals("ADMIN", adminAfter.getRoleName());
        assertEquals("Active", adminAfter.getStatus());
        assertNotEquals(adminBefore.getPasswordHash(), adminAfter.getPasswordHash());
        assertEquals(otherUserBefore.getPasswordHash(), userDAO.findByUsername("inv_manager").orElseThrow().getPasswordHash());
        assertEquals(itemCountBefore, itemDAO.findAll().size());
        assertEquals(userCountBefore, userDAO.findAll().size());

        // Confirm successful login with the new password and rejection of an incorrect password
        User signedIn = authService.login("admin", newPass);
        assertEquals(adminBefore.getUserId(), signedIn.getUserId());
        assertEquals("ADMIN", signedIn.getRoleName());
        assertTrue(SessionManager.isAuthenticated());
        assertThrows(IllegalArgumentException.class, () -> authService.login("admin", "IncorrectPassword!99"));
    }

    @Test
    void testPersistenceAcrossCleanRestartAndLocalDefaults() throws Exception {
        DatabaseSettings settings = bootTempDerby("restart_persist_db");
        assertTrue(DatabaseConnection.testConnectionDetailed(settings).connected());

        ItemDAO itemDAO = new ItemDAO();
        com.werabe.inventory.model.Item persisted = new com.werabe.inventory.model.Item();
        persisted.setItemCode("WRU-PERSIST-001");
        persisted.setItemName("Restart Persistence Check Unit");
        persisted.setCategoryId(1);
        persisted.setDescription("Ensures Derby Embedded persists records across app restarts");
        persisted.setQuantity(7);
        persisted.setUnit("Unit");
        persisted.setUnitPrice(new BigDecimal("1200.00"));
        persisted.setMinStockLevel(2);
        persisted.setMaxStockLevel(25);
        persisted.setLocation("Main Store");
        persisted.setDepartmentId(1);
        persisted.setSupplierId(1);
        persisted.setCondition("New");
        persisted.setStatus("Available");
        persisted.setDateAdded(LocalDate.now());
        int createdId = itemDAO.insert(persisted);
        assertTrue(createdId > 0);

        // Shut down Derby completely to simulate closing NetBeans/WUMS
        DatabaseConnection.shutdownDerby(settings);
        DatabaseConnection.configure(settings);

        // Reopen the exact same database directory and verify the item and total_value persisted
        com.werabe.inventory.model.Item reloaded = itemDAO.findById(createdId).orElseThrow();
        assertEquals("WRU-PERSIST-001", reloaded.getItemCode());
        assertEquals(7, reloaded.getQuantity());
        assertEquals(0, new BigDecimal("8400.00").compareTo(reloaded.getTotalValue()));

        // Clean up only the test-inserted record inside the isolated @TempDir DB
        itemDAO.delete(createdId);
        assertTrue(itemDAO.findById(createdId).isEmpty());
    }
}
