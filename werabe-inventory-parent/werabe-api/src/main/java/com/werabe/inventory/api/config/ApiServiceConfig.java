package com.werabe.inventory.api.config;

import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.dao.AuditLogDAO;
import com.werabe.inventory.dao.CategoryDAO;
import com.werabe.inventory.dao.DamagedItemDAO;
import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.dao.EmployeeDAO;
import com.werabe.inventory.dao.IssueDAO;
import com.werabe.inventory.dao.ItemDAO;
import com.werabe.inventory.dao.LocationDAO;
import com.werabe.inventory.dao.PermissionDAO;
import com.werabe.inventory.dao.PurchaseDAO;
import com.werabe.inventory.dao.ReportDAO;
import com.werabe.inventory.dao.RequestDAO;
import com.werabe.inventory.dao.RoleDAO;
import com.werabe.inventory.dao.ReturnDAO;
import com.werabe.inventory.dao.StockDAO;
import com.werabe.inventory.dao.SupplierDAO;
import com.werabe.inventory.dao.UserDAO;
import com.werabe.inventory.service.ActorProvider;
import com.werabe.inventory.service.AuditService;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.service.IssueService;
import com.werabe.inventory.service.PurchaseService;
import com.werabe.inventory.service.ReportService;
import com.werabe.inventory.service.RequestService;
import com.werabe.inventory.service.StockService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires framework-neutral core services and DAOs to API infrastructure only.
 * No core class gains a Spring dependency.
 */
@Configuration
public class ApiServiceConfig {

    @Bean
    public UserDAO userDAO(ConnectionProvider connectionProvider) {
        return new UserDAO(connectionProvider);
    }

    @Bean
    public RoleDAO roleDAO(ConnectionProvider connectionProvider) {
        return new RoleDAO(connectionProvider);
    }

    @Bean
    public PermissionDAO permissionDAO(ConnectionProvider connectionProvider) {
        return new PermissionDAO(connectionProvider);
    }

    @Bean
    public AuditLogDAO auditLogDAO(ConnectionProvider connectionProvider) {
        return new AuditLogDAO(connectionProvider);
    }

    @Bean
    public AuditService auditService(AuditLogDAO auditLogDAO,
                                     ActorProvider actorProvider) {
        return new AuditService(auditLogDAO, actorProvider);
    }

    @Bean
    public AuthenticationService authenticationService(UserDAO userDAO,
                                                       AuditService auditService,
                                                       ActorProvider actorProvider) {
        return new AuthenticationService(userDAO, auditService, actorProvider);
    }

    @Bean
    public ItemDAO itemDAO(ConnectionProvider connectionProvider) {
        return new ItemDAO(connectionProvider);
    }

    @Bean
    public InventoryService inventoryService(ItemDAO itemDAO,
                                             AuditService auditService) {
        return new InventoryService(itemDAO, auditService);
    }

    @Bean
    public ReportDAO reportDAO(ConnectionProvider connectionProvider) {
        return new ReportDAO(connectionProvider);
    }

    @Bean
    public ReportService reportService(ReportDAO reportDAO) {
        return new ReportService(reportDAO);
    }

    @Bean
    public CategoryDAO categoryDAO(ConnectionProvider connectionProvider) {
        return new CategoryDAO(connectionProvider);
    }

    @Bean
    public DepartmentDAO departmentDAO(ConnectionProvider connectionProvider) {
        return new DepartmentDAO(connectionProvider);
    }

    @Bean
    public LocationDAO locationDAO(ConnectionProvider connectionProvider) {
        return new LocationDAO(connectionProvider);
    }

    @Bean
    public EmployeeDAO employeeDAO(ConnectionProvider connectionProvider) {
        return new EmployeeDAO(connectionProvider);
    }

    @Bean
    public SupplierDAO supplierDAO(ConnectionProvider connectionProvider) {
        return new SupplierDAO(connectionProvider);
    }

    @Bean
    public StockDAO stockDAO(ConnectionProvider connectionProvider) {
        return new StockDAO(connectionProvider);
    }

    @Bean
    public IssueDAO issueDAO(ConnectionProvider connectionProvider) {
        return new IssueDAO(connectionProvider);
    }

    @Bean
    public ReturnDAO returnDAO(ConnectionProvider connectionProvider) {
        return new ReturnDAO(connectionProvider);
    }

    @Bean
    public DamagedItemDAO damagedItemDAO(ConnectionProvider connectionProvider) {
        return new DamagedItemDAO(connectionProvider);
    }

    @Bean
    public RequestDAO requestDAO(ConnectionProvider connectionProvider) {
        return new RequestDAO(connectionProvider);
    }

    @Bean
    public PurchaseDAO purchaseDAO(ConnectionProvider connectionProvider) {
        return new PurchaseDAO(connectionProvider);
    }

    @Bean
    public StockService stockService(StockDAO stockDAO,
                                     AuditService auditService,
                                     ActorProvider actorProvider) {
        return new StockService(stockDAO, auditService, actorProvider);
    }

    @Bean
    public IssueService issueService(IssueDAO issueDAO,
                                     ReturnDAO returnDAO,
                                     DamagedItemDAO damagedItemDAO,
                                     AuditService auditService,
                                     ActorProvider actorProvider) {
        return new IssueService(issueDAO, returnDAO, damagedItemDAO, auditService, actorProvider);
    }

    @Bean
    public RequestService requestService(RequestDAO requestDAO,
                                         AuditService auditService,
                                         ActorProvider actorProvider) {
        return new RequestService(requestDAO, auditService, actorProvider);
    }

    @Bean
    public PurchaseService purchaseService(PurchaseDAO purchaseDAO,
                                           AuditService auditService,
                                           ActorProvider actorProvider) {
        return new PurchaseService(purchaseDAO, auditService, actorProvider);
    }
}
