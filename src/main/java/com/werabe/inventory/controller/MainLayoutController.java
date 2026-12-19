package com.werabe.inventory.controller;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.AnimationUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.List;
import java.util.Objects;

public class MainLayoutController {

    @FXML private BorderPane rootPane;
    @FXML private VBox sidebar;
    @FXML private VBox navMenuContainer;
    @FXML private Label pageBreadcrumbLabel;
    @FXML private TextField globalSearchField;
    @FXML private Button themeToggleBtn;
    @FXML private Button alertBadgeBtn;
    @FXML private Label currentUserLabel;
    @FXML private Label currentRoleLabel;
    @FXML private StackPane contentHost;
    @FXML private ImageView sidebarLogoView;

    @FXML private Button btnDashboard;
    @FXML private Button btnInventory;
    @FXML private Button btnCategories;
    @FXML private Button btnDepartments;
    @FXML private Button btnEmployees;
    @FXML private Button btnSuppliers;
    @FXML private Button btnPurchases;
    @FXML private Button btnStockIn;
    @FXML private Button btnStockOut;
    @FXML private Button btnIssuedItems;
    @FXML private Button btnReturnedItems;
    @FXML private Button btnDamagedItems;
    @FXML private Button btnRequests;
    @FXML private Button btnReports;
    @FXML private Button btnUsers;
    @FXML private Button btnSettings;

    private final AuthenticationService authService = new AuthenticationService();
    private final InventoryService inventoryService = new InventoryService();
    private boolean sidebarVisible = true;

    @FXML
    public void initialize() {
        try (InputStream is = getClass().getResourceAsStream("/images/logo.png")) {
            if (is != null && sidebarLogoView != null) {
                sidebarLogoView.setImage(new Image(is));
            }
        } catch (Exception ignored) {
        }
        User user = SessionManager.getCurrentUser();
        if (user != null) {
            currentUserLabel.setText(user.getFullName());
            currentRoleLabel.setText(user.getRoleName());
        }
        applyRoleVisibility();
        refreshAlertCount();
        openDashboard();
    }

    private void applyRoleVisibility() {
        boolean isAdmin = SessionManager.hasRole("ADMIN");
        boolean canManageStock = SessionManager.hasPermission("STOCK_MANAGE");
        boolean canPurchase = SessionManager.hasPermission("PURCHASE_MANAGE");
        boolean canIssue = SessionManager.hasPermission("ISSUE_MANAGE");
        boolean canReport = SessionManager.hasPermission("REPORTS_EXPORT");

        setVisibleManaged(btnUsers, isAdmin);
        setVisibleManaged(btnCategories, isAdmin || canManageStock);
        setVisibleManaged(btnDepartments, isAdmin || SessionManager.hasRole("DEPARTMENT_MANAGER"));
        setVisibleManaged(btnEmployees, isAdmin || canIssue || SessionManager.hasRole("DEPARTMENT_MANAGER"));
        setVisibleManaged(btnSuppliers, isAdmin || canPurchase);
        setVisibleManaged(btnPurchases, isAdmin || canPurchase);
        setVisibleManaged(btnStockIn, isAdmin || canManageStock);
        setVisibleManaged(btnStockOut, isAdmin || canManageStock);
        setVisibleManaged(btnIssuedItems, isAdmin || canIssue || SessionManager.hasRole("STAFF"));
        setVisibleManaged(btnReturnedItems, isAdmin || canIssue);
        setVisibleManaged(btnDamagedItems, isAdmin || canManageStock);
        setVisibleManaged(btnReports, isAdmin || canReport);
    }

    private void setVisibleManaged(Button btn, boolean visible) {
        if (btn != null) {
            btn.setVisible(visible);
            btn.setManaged(visible);
        }
    }

    public void refreshAlertCount() {
        try {
            List<Item> low = inventoryService.getLowStockItems();
            alertBadgeBtn.setText("Alerts (" + low.size() + ")");
        } catch (Exception ignored) {
            alertBadgeBtn.setText("Alerts");
        }
    }

    @FXML
    public void toggleSidebar() {
        sidebarVisible = !sidebarVisible;
        sidebar.setVisible(sidebarVisible);
        sidebar.setManaged(sidebarVisible);
    }

    @FXML
    public void toggleTheme() {
        boolean dark = !SessionManager.isDarkMode();
        SessionManager.setDarkMode(dark);
        if (dark) {
            rootPane.getStyleClass().add("dark-theme");
            themeToggleBtn.setText("Light Theme");
        } else {
            rootPane.getStyleClass().remove("dark-theme");
            themeToggleBtn.setText("Dark Theme");
        }
    }

    @FXML
    public void showLowStockAlerts() {
        try {
            List<Item> low = inventoryService.getLowStockItems();
            if (low.isEmpty()) {
                AlertUtil.showInfo("Inventory Alerts", "All Werabe University stock levels are currently healthy.");
                return;
            }
            StringBuilder sb = new StringBuilder("Items requiring attention:\n\n");
            for (Item item : low) {
                sb.append("• ").append(item.getItemCode()).append(" — ").append(item.getItemName())
                        .append(" (Qty: ").append(item.getQuantity()).append(" / Min: ").append(item.getMinStockLevel())
                        .append(") [").append(item.getStatus()).append("]\n");
            }
            AlertUtil.showWarning("Low Stock & Out of Stock Alerts", sb.toString());
        } catch (Exception ex) {
            AlertUtil.showError("Alert Load Error", DatabaseConnection.formatDiagnosticMessage(ex));
        }
    }

    @FXML public void openDashboard() { loadView("/fxml/dashboard.fxml", "Dashboard", btnDashboard); }
    @FXML public void openInventory() { loadView("/fxml/inventory.fxml", "Inventory", btnInventory); }
    @FXML public void openCategories() { loadView("/fxml/categories.fxml", "Categories", btnCategories); }
    @FXML public void openDepartments() { loadView("/fxml/departments.fxml", "Departments", btnDepartments); }
    @FXML public void openEmployees() { loadView("/fxml/employees.fxml", "Employees", btnEmployees); }
    @FXML public void openSuppliers() { loadView("/fxml/suppliers.fxml", "Suppliers", btnSuppliers); }
    @FXML public void openPurchases() { loadView("/fxml/purchases.fxml", "Purchases", btnPurchases); }
    @FXML public void openStockIn() { loadStockView(0, "Stock In", btnStockIn); }
    @FXML public void openStockOut() { loadStockView(1, "Stock Out", btnStockOut); }
    @FXML public void openIssuedItems() { loadView("/fxml/issued-items.fxml", "Issued Items", btnIssuedItems); }
    @FXML public void openReturnedItems() { loadView("/fxml/returned-items.fxml", "Returned Items", btnReturnedItems); }
    @FXML public void openDamagedItems() { loadView("/fxml/damaged-items.fxml", "Damaged Items", btnDamagedItems); }
    @FXML public void openRequests() { loadView("/fxml/requests.fxml", "Requests", btnRequests); }
    @FXML public void openReports() { loadView("/fxml/reports.fxml", "Reports", btnReports); }
    @FXML public void openUsers() { loadView("/fxml/users.fxml", "Users", btnUsers); }
    @FXML public void openSettings() { loadView("/fxml/settings.fxml", "Settings", btnSettings); }

    @FXML
    public void handleLogout() {
        if (!AlertUtil.showConfirmation("Sign Out", "Are you sure you want to log out of Werabe University IMS?")) {
            return;
        }
        authService.logout();
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource("/fxml/login.fxml")));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            javafx.geometry.Rectangle2D bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
            double[] dims = com.werabe.inventory.Main.computeFittedSize(
                    bounds.getWidth(), bounds.getHeight(),
                    com.werabe.inventory.Main.LOGIN_PREF_WIDTH,
                    com.werabe.inventory.Main.LOGIN_PREF_HEIGHT,
                    com.werabe.inventory.Main.LOGIN_MIN_WIDTH,
                    com.werabe.inventory.Main.LOGIN_MIN_HEIGHT
            );
            Scene scene = new Scene(root, dims[0], dims[1]);
            scene.getStylesheets().addAll(
                    Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm(),
                    Objects.requireNonNull(getClass().getResource("/css/login.css")).toExternalForm()
            );
            stage.setScene(scene);
            com.werabe.inventory.Main.fitStageToScreen(
                    stage,
                    com.werabe.inventory.Main.LOGIN_PREF_WIDTH,
                    com.werabe.inventory.Main.LOGIN_PREF_HEIGHT,
                    com.werabe.inventory.Main.LOGIN_MIN_WIDTH,
                    com.werabe.inventory.Main.LOGIN_MIN_HEIGHT
            );
        } catch (Exception ex) {
            AlertUtil.showError("Logout Error", "Could not return to login screen.");
        }
    }

    private void loadStockView(int tabIndex, String title, Button activeBtn) {
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource("/fxml/stock.fxml")));
            Node view = loader.load();
            StockController controller = loader.getController();
            controller.selectTab(tabIndex);
            setActiveContent(view, title, activeBtn);
        } catch (Exception ex) {
            AlertUtil.showError("View Load Error", "Could not open " + title + " module.");
        }
    }

    private void loadView(String fxmlPath, String title, Button activeBtn) {
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource(fxmlPath)));
            Node view = loader.load();
            Object ctrl = loader.getController();
            if (ctrl instanceof DashboardController dc) {
                dc.setLayoutController(this);
            }
            setActiveContent(view, title, activeBtn);
        } catch (Exception ex) {
            AlertUtil.showError("View Load Error", "Could not open " + title + " module.");
        }
    }

    private void setActiveContent(Node view, String title, Button activeBtn) {
        pageBreadcrumbLabel.setText("Werabe University / " + title);
        for (Node n : navMenuContainer.getChildren()) {
            n.getStyleClass().remove("nav-button-active");
        }
        if (activeBtn != null && !activeBtn.getStyleClass().contains("nav-button-active")) {
            activeBtn.getStyleClass().add("nav-button-active");
        }
        contentHost.getChildren().setAll(view);
        AnimationUtil.fadeIn(view, 220);
        refreshAlertCount();
    }
}
