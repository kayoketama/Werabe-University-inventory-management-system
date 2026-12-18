package com.werabe.inventory;

import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseInitializer;
import com.werabe.inventory.config.DatabaseSettings;
import com.werabe.inventory.config.DatabaseType;
import com.werabe.inventory.dao.AuditLogDAO;
import com.werabe.inventory.dao.CategoryDAO;
import com.werabe.inventory.dao.DamagedItemDAO;
import com.werabe.inventory.dao.IssueDAO;
import com.werabe.inventory.dao.ItemDAO;
import com.werabe.inventory.dao.LocationDAO;
import com.werabe.inventory.dao.ReportDAO;
import com.werabe.inventory.dao.StockDAO;
import com.werabe.inventory.dao.UserDAO;
import com.werabe.inventory.model.Category;
import com.werabe.inventory.model.DamagedItem;
import com.werabe.inventory.model.DashboardMetrics;
import com.werabe.inventory.model.IssuedItem;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.model.Location;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.ActorProvider;
import com.werabe.inventory.service.AuditService;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.service.ReportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies Apache Derby Embedded initialization, CRUD operations, authentication,
 * atomic transactions, reporting, and MySQL/Derby configuration switching.
 */
class DerbyDatabaseIntegrationTest {

    @TempDir
    Path tempDir;

    private DatabaseSettings activeDerbySettings;

    @AfterEach
    void tearDown() {
        if (activeDerbySettings != null) {
            DatabaseConnection.shutdownDerby(activeDerbySettings);
            activeDerbySettings = null;
        }
        DatabaseConnection.reloadConfig();
    }

    private ConnectionProvider bootFreshDerby() {
        String dbPath = tempDir.resolve("wums_derby_test").toString();
        activeDerbySettings = DatabaseSettings.forDerbyEmbedded(dbPath, "", "", true);
        DatabaseConnection.configure(activeDerbySettings);
        return DatabaseConnection::getConnection;
    }

    @Test
    void testDatabaseInitializationCreatesAllTablesAndIsIdempotent() throws Exception {
        ConnectionProvider provider = bootFreshDerby();

        DatabaseConnection.ConnectionTestResult check = DatabaseConnection.testConnectionDetailed(activeDerbySettings);
        assertTrue(check.connected(), check.message());
        assertEquals(DatabaseType.DERBY_EMBEDDED, check.databaseType());

        Set<String> tables = new HashSet<>();
        try (Connection conn = provider.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME").toUpperCase());
                }
            }
            assertFalse(DatabaseInitializer.ensureInitialized(conn),
                    "Second initialization call must detect existing schema and be a no-op");
        }

        List<String> expectedTables = List.of(
                "ROLES", "PERMISSIONS", "ROLE_PERMISSIONS", "USERS", "USER_ROLES",
                "CATEGORIES", "DEPARTMENTS", "LOCATIONS", "EMPLOYEES", "SUPPLIERS",
                "ITEMS", "PURCHASES", "PURCHASE_ITEMS", "STOCK_TRANSACTIONS", "STOCK_IN",
                "STOCK_OUT", "ISSUED_ITEMS", "RETURNED_ITEMS", "DAMAGED_ITEMS",
                "INVENTORY_REQUESTS", "REQUEST_ITEMS", "AUDIT_LOGS"
        );
        for (String table : expectedTables) {
            assertTrue(tables.contains(table), "Expected Derby table missing: " + table);
        }
    }

    @Test
    void testCrudOperationsAndGeneratedTotalValue() throws Exception {
        ConnectionProvider provider = bootFreshDerby();

        CategoryDAO categoryDAO = new CategoryDAO(provider);
        Category newCat = new Category(0, "Drones", "Survey UAV equipment");
        categoryDAO.insert(newCat);
        assertTrue(categoryDAO.findAll().stream().anyMatch(c -> "Drones".equals(c.getCategoryName())));

        LocationDAO locationDAO = new LocationDAO(provider);
        Location loc = new Location();
        loc.setBuildingName("Innovation Center");
        loc.setRoomNumber("Room-301");
        loc.setCampusZone("Technology Campus");
        loc.setDescription("Robotics storage");
        Location savedLoc = locationDAO.insert(loc);
        assertTrue(savedLoc.getLocationId() > 0);
        assertTrue(locationDAO.existsByBuildingAndRoom("innovation center", "room-301", null));
        assertFalse(locationDAO.existsByBuildingAndRoom("innovation center", "room-301", savedLoc.getLocationId()));
        assertTrue(locationDAO.delete(savedLoc.getLocationId()));

        ItemDAO itemDAO = new ItemDAO(provider);
        Item item = new Item();
        item.setItemCode("WRU-DRN-900");
        item.setItemName("Test Lab Kit");
        item.setCategoryId(1);
        item.setDescription("Derby CRUD verification item");
        item.setQuantity(5);
        item.setUnit("Set");
        item.setUnitPrice(new BigDecimal("1200.50"));
        item.setMinStockLevel(2);
        item.setMaxStockLevel(20);
        item.setLocation("Block B, Lab-204");
        item.setDepartmentId(1);
        item.setSupplierId(1);
        item.setCondition("New");
        item.setStatus("Available");
        item.setDateAdded(LocalDate.now());

        int id = itemDAO.insert(item);
        assertTrue(id > 0);
        assertTrue(itemDAO.existsByCode("WRU-DRN-900", null));
        assertFalse(itemDAO.existsByCode("WRU-DRN-900", id));

        Item loaded = itemDAO.findById(id).orElseThrow();
        assertEquals(0, new BigDecimal("6002.50").compareTo(loaded.getTotalValue()),
                "Generated column total_value should equal quantity * unit_price");

        loaded.setQuantity(8);
        itemDAO.update(loaded);
        assertEquals(8, itemDAO.findById(id).orElseThrow().getQuantity());

        itemDAO.delete(id);
        assertTrue(itemDAO.findById(id).isEmpty());
    }

    @Test
    void testAuthenticationAndAuditTrailOnDerby() throws Exception {
        ConnectionProvider provider = bootFreshDerby();
        UserDAO userDAO = new UserDAO(provider);
        AuditLogDAO auditLogDAO = new AuditLogDAO(provider);
        ActorProvider actorProvider = ActorProvider.NO_ACTOR;
        AuditService auditService = new AuditService(auditLogDAO, actorProvider);
        AuthenticationService authService = new AuthenticationService(userDAO, auditService, actorProvider);

        User admin = userDAO.findByUsername("admin").orElseThrow();
        String tempSecret = "DerbyTestPass@2026";
        authService.changePassword(admin.getUserId(), tempSecret);

        AuthenticationService.AuthenticationResult result = authService.authenticate("admin", tempSecret);
        assertEquals("ADMIN", result.user().getRoleName());
        assertTrue(result.permissions().contains("USER_ADMIN"));

        assertThrows(IllegalArgumentException.class,
                () -> authService.authenticate("admin", "IncorrectPassword123"));

        assertFalse(auditLogDAO.findByDateRange(null, null).isEmpty(),
                "Audit logs should capture password change and login events");
    }

    @Test
    void testTransactionsAndReportsOnDerby() throws Exception {
        ConnectionProvider provider = bootFreshDerby();
        ItemDAO itemDAO = new ItemDAO(provider);
        StockDAO stockDAO = new StockDAO(provider);
        IssueDAO issueDAO = new IssueDAO(provider);
        DamagedItemDAO damagedItemDAO = new DamagedItemDAO(provider);
        ReportDAO reportDAO = new ReportDAO(provider);
        ReportService reportService = new ReportService(reportDAO);

        int initialQty = itemDAO.findById(1).orElseThrow().getQuantity();

        stockDAO.recordStockIn(1, 5, 1, "DERBY-IN-01", LocalDate.now(), "Test Officer", 1, "Restock");
        assertEquals(initialQty + 5, itemDAO.findById(1).orElseThrow().getQuantity());

        assertThrows(IllegalStateException.class,
                () -> stockDAO.recordStockOut(1, initialQty + 500, 1, "Requester", "Approver",
                        LocalDate.now(), "Should rollback", 1, "DERBY-OUT-FAIL", "Oversized request"));
        assertEquals(initialQty + 5, itemDAO.findById(1).orElseThrow().getQuantity(),
                "Failed stock-out must roll back without altering quantity");

        IssuedItem issue = new IssuedItem();
        issue.setItemId(1);
        issue.setEmployeeId(1);
        issue.setDepartmentId(1);
        issue.setQuantity(2);
        issue.setIssueDate(LocalDate.now().minusDays(10));
        issue.setExpectedReturnDate(LocalDate.now().minusDays(2));
        issue.setIssuedBy(1);
        issue.setNotes("Derby issue test");
        int issueId = issueDAO.issueItemAtomic(issue);
        assertTrue(issueId > 0);
        issueDAO.markOverdueItems();
        assertTrue(issueDAO.findAll().stream()
                .anyMatch(i -> i.getIssueId() == issueId && "Overdue".equals(i.getStatus())));

        DamagedItem dmg = new DamagedItem();
        dmg.setItemId(1);
        dmg.setQuantity(1);
        dmg.setDamageType("Electrical");
        dmg.setDescription("Surge test damage");
        dmg.setReportedBy("Test Tech");
        dmg.setDate(LocalDate.now());
        dmg.setEstimatedLoss(new BigDecimal("1000.00"));
        dmg.setActionTaken("Pending Review");
        damagedItemDAO.recordDamageAtomic(dmg, 1);

        assertEquals(initialQty + 2, itemDAO.findById(1).orElseThrow().getQuantity());

        DashboardMetrics metrics = reportDAO.loadDashboardMetrics();
        assertTrue(metrics.getTotalItems() >= 10);
        assertFalse(metrics.getInventoryByDepartment().isEmpty());
        assertFalse(metrics.getItemsByCategory().isEmpty());
        assertFalse(metrics.getStockInMonthly().isEmpty());

        assertFalse(reportService.generateReport("Complete Inventory Report").rows().isEmpty());
        assertFalse(reportService.generateReport("Audit Log Report").rows().isEmpty());
    }

    @Test
    void testSwitchingSettingsBetweenMySqlAndDerby() {
        Properties mysqlProps = new Properties();
        mysqlProps.setProperty("db.type", "mysql");
        mysqlProps.setProperty("db.url", "jdbc:mysql://localhost:3306/werabe_inventory");
        mysqlProps.setProperty("db.username", "werabe_app");
        DatabaseSettings mysql = DatabaseSettings.fromPropertiesAndEnv(mysqlProps);
        assertEquals(DatabaseType.MYSQL, mysql.getType());
        assertEquals("com.mysql.cj.jdbc.Driver", mysql.getDriverClassName());
        assertEquals("SELECT 1", mysql.getHealthCheckQuery());

        DatabaseSettings embedded = DatabaseSettings.forDerbyEmbedded("dev_wums_derby", "", "", true);
        assertEquals(DatabaseType.DERBY_EMBEDDED, embedded.getType());
        assertEquals("jdbc:derby:dev_wums_derby;create=true", embedded.getJdbcUrl());
        assertEquals("org.apache.derby.jdbc.EmbeddedDriver", embedded.getDriverClassName());
        assertEquals("SELECT 1 FROM SYSIBM.SYSDUMMY1", embedded.getHealthCheckQuery());

        DatabaseSettings network = DatabaseSettings.forDerbyNetwork("localhost", 1527, "werabe_inventory", "app", "", true);
        assertEquals(DatabaseType.DERBY_NETWORK, network.getType());
        assertEquals("jdbc:derby://localhost:1527/werabe_inventory;create=true", network.getJdbcUrl());
        assertEquals("org.apache.derby.jdbc.ClientDriver", network.getDriverClassName());
        assertEquals("SELECT 1 FROM SYSIBM.SYSDUMMY1", network.getHealthCheckQuery());

        assertThrows(IllegalArgumentException.class,
                () -> DatabaseSettings.forDerbyEmbedded("bad;bootPassword=x", "", "", true));
    }
}
