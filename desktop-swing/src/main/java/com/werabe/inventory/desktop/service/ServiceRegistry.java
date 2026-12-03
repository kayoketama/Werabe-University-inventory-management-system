package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.auth.SessionContext;
import com.werabe.inventory.desktop.config.AppConfig;

/**
 * Simple dependency registry wiring configuration, HTTP client, session state, and domain services.
 */
public class ServiceRegistry {

    private final AppConfig config;
    private final SessionContext sessionContext;
    private final ApiClient apiClient;

    private final AuthService authService;
    private final DashboardService dashboardService;
    private final InventoryService inventoryService;
    private final CategoryService categoryService;
    private final DepartmentService departmentService;
    private final SupplierService supplierService;
    private final LocationService locationService;
    private final StockService stockService;
    private final RequestService requestService;
    private final AssetLifecycleService assetLifecycleService;
    private final UserService userService;
    private final AuditService auditService;
    private final ReportService reportService;

    public ServiceRegistry(AppConfig config) {
        this.config = config;
        this.sessionContext = new SessionContext();
        this.apiClient = new ApiClient(config, sessionContext);

        this.authService = new AuthService(apiClient, sessionContext);
        this.dashboardService = new DashboardService(apiClient);
        this.inventoryService = new InventoryService(apiClient);
        this.categoryService = new CategoryService(apiClient);
        this.departmentService = new DepartmentService(apiClient);
        this.supplierService = new SupplierService(apiClient);
        this.locationService = new LocationService(apiClient);
        this.stockService = new StockService(apiClient);
        this.requestService = new RequestService(apiClient);
        this.assetLifecycleService = new AssetLifecycleService(apiClient);
        this.userService = new UserService(apiClient);
        this.auditService = new AuditService(apiClient);
        this.reportService = new ReportService(
                inventoryService,
                stockService,
                assetLifecycleService,
                requestService,
                departmentService,
                supplierService,
                auditService
        );
    }

    public AppConfig getConfig() { return config; }
    public SessionContext getSessionContext() { return sessionContext; }
    public ApiClient getApiClient() { return apiClient; }
    public AuthService getAuthService() { return authService; }
    public DashboardService getDashboardService() { return dashboardService; }
    public InventoryService getInventoryService() { return inventoryService; }
    public CategoryService getCategoryService() { return categoryService; }
    public DepartmentService getDepartmentService() { return departmentService; }
    public SupplierService getSupplierService() { return supplierService; }
    public LocationService getLocationService() { return locationService; }
    public StockService getStockService() { return stockService; }
    public RequestService getRequestService() { return requestService; }
    public AssetLifecycleService getAssetLifecycleService() { return assetLifecycleService; }
    public UserService getUserService() { return userService; }
    public AuditService getAuditService() { return auditService; }
    public ReportService getReportService() { return reportService; }
}
