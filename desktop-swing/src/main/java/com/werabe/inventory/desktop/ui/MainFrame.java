package com.werabe.inventory.desktop.ui;

import com.werabe.inventory.desktop.auth.SessionContext.UserSession;
import com.werabe.inventory.desktop.auth.UserRole;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.ui.panels.AuditLogsPanel;
import com.werabe.inventory.desktop.ui.panels.CategoriesPanel;
import com.werabe.inventory.desktop.ui.panels.DamagedItemsPanel;
import com.werabe.inventory.desktop.ui.panels.DashboardPanel;
import com.werabe.inventory.desktop.ui.panels.DepartmentsPanel;
import com.werabe.inventory.desktop.ui.panels.InventoryPanel;
import com.werabe.inventory.desktop.ui.panels.IssuedItemsPanel;
import com.werabe.inventory.desktop.ui.panels.LocationsPanel;
import com.werabe.inventory.desktop.ui.panels.RefreshablePanel;
import com.werabe.inventory.desktop.ui.panels.ReportsPanel;
import com.werabe.inventory.desktop.ui.panels.RequestsPanel;
import com.werabe.inventory.desktop.ui.panels.ReturnedItemsPanel;
import com.werabe.inventory.desktop.ui.panels.StockMovementPanel;
import com.werabe.inventory.desktop.ui.panels.SuppliersPanel;
import com.werabe.inventory.desktop.ui.panels.UsersAndRolesPanel;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Primary desktop shell featuring institutional Werabe University header,
 * RBAC-filtered sidebar navigation, CardLayout module workspace, and clean JWT logout.
 */
public class MainFrame extends JFrame {

    private final ServiceRegistry services;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel workspacePanel = new JPanel(cardLayout);
    private final Map<String, JPanel> modulePanels = new LinkedHashMap<>();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final AtomicBoolean sessionExpiredHandled = new AtomicBoolean(false);

    private String activeKey = "DASHBOARD";

    public MainFrame(ServiceRegistry services) {
        this.services = services;
        setTitle("WERABE UNIVERSITY — Inventory Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1380, 860);
        setMinimumSize(new Dimension(1100, 720));
        setLocationRelativeTo(null);

        ImageIcon icon = UiTheme.loadUniversityLogo(64, 64);
        if (icon != null) {
            setIconImage(icon.getImage());
        }

        services.getApiClient().setUnauthorizedHandler(this::handleSessionExpired);

        setLayout(new BorderLayout());
        add(buildTopHeader(), BorderLayout.NORTH);
        add(buildSidebar(), BorderLayout.WEST);
        add(workspacePanel, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        registerAuthorizedModules();
        registerShortcuts();
        navigateTo("DASHBOARD");
    }

    private void registerShortcuts() {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refreshActiveModule");
        getRootPane().getActionMap().put("refreshActiveModule", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                services.getApiClient().invalidateCache();
                JPanel activePanel = modulePanels.get(activeKey);
                if (activePanel instanceof RefreshablePanel refreshable) {
                    refreshable.refreshData();
                }
            }
        });
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.NAVY);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, UiTheme.OCHRE),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)
        ));

        // Left branding
        JPanel brandPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandPanel.setOpaque(false);
        ImageIcon logo = UiTheme.loadUniversityLogo(42, 42);
        if (logo != null) {
            brandPanel.add(new JLabel(logo));
        }
        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        JLabel uniTitle = new JLabel("WERABE UNIVERSITY");
        uniTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        uniTitle.setForeground(Color.WHITE);
        JLabel sysTitle = new JLabel("Inventory Management System — Desktop Client");
        sysTitle.setFont(UiTheme.FONT_SMALL);
        sysTitle.setForeground(new Color(0xCB, 0xD5, 0xE1));
        titleStack.add(uniTitle);
        titleStack.add(sysTitle);
        brandPanel.add(titleStack);

        // Right session info & logout
        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        userPanel.setOpaque(false);
        UserSession session = services.getSessionContext().getCurrentUser();
        String userText = session != null ? session.getFullName() : "User";
        String roleText = session != null ? session.getRole().name() : "STAFF";

        JLabel userBadge = new JLabel(userText + "  [" + roleText + "]");
        userBadge.setFont(UiTheme.FONT_BODY_BOLD);
        userBadge.setForeground(Color.WHITE);
        userBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3B, 0x59, 0x98), 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));

        JButton logoutBtn = UiTheme.accentButton("Logout");
        logoutBtn.addActionListener(e -> performLogout(true));

        userPanel.add(userBadge);
        userPanel.add(logoutBtn);

        header.add(brandPanel, BorderLayout.WEST);
        header.add(userPanel, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel sidebarWrapper = new JPanel(new BorderLayout());
        sidebarWrapper.setBackground(UiTheme.BG_SIDEBAR);
        sidebarWrapper.setPreferredSize(new Dimension(240, 0));

        JPanel navList = new JPanel();
        navList.setBackground(UiTheme.BG_SIDEBAR);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));

        UserRole role = services.getSessionContext().getCurrentRole();

        addSectionHeader(navList, "CORE OPERATIONS");
        addNavButton(navList, "DASHBOARD", "Dashboard");
        addNavButton(navList, "INVENTORY", "Inventory Items");
        addNavButton(navList, "REQUESTS", "Inventory Requests");

        if (role.canManageStock()) {
            addSectionHeader(navList, "STOCK MOVEMENTS");
            addNavButton(navList, "STOCK_IN", "Stock In");
            addNavButton(navList, "STOCK_OUT", "Stock Out");
        }

        addSectionHeader(navList, "ASSET LIFECYCLE");
        addNavButton(navList, "ISSUED", "Issued Items");
        if (role.canManageAssets()) {
            addNavButton(navList, "RETURNED", "Returned Items");
            addNavButton(navList, "DAMAGED", "Damaged Items");
        }

        if (role.canManageMasterData() || role.canViewDepartmentsAndSuppliers()) {
            addSectionHeader(navList, "MASTER DATA");
            if (role.canManageMasterData()) {
                addNavButton(navList, "CATEGORIES", "Categories");
                addNavButton(navList, "LOCATIONS", "Locations");
            }
            if (role.canViewDepartmentsAndSuppliers()) {
                addNavButton(navList, "DEPARTMENTS", "Departments");
                addNavButton(navList, "SUPPLIERS", "Suppliers");
            }
        }

        if (role.canViewReports() || role.canViewAuditLogs() || role.canManageUsers()) {
            addSectionHeader(navList, "GOVERNANCE & REPORTS");
            if (role.canViewReports()) {
                addNavButton(navList, "REPORTS", "Reports & Exports");
            }
            if (role.canViewAuditLogs()) {
                addNavButton(navList, "AUDIT_LOGS", "Audit Logs");
            }
            if (role.canManageUsers()) {
                addNavButton(navList, "USERS_ROLES", "Users & Roles");
            }
        }

        navList.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(navList);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BG_SIDEBAR);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBackground(UiTheme.BG_SIDEBAR);
        bottomBar.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        JButton sideLogout = UiTheme.dangerButton("Sign Out");
        sideLogout.addActionListener(e -> performLogout(true));
        bottomBar.add(sideLogout, BorderLayout.CENTER);

        sidebarWrapper.add(scroll, BorderLayout.CENTER);
        sidebarWrapper.add(bottomBar, BorderLayout.SOUTH);
        return sidebarWrapper;
    }

    private void addSectionHeader(JPanel container, String label) {
        container.add(Box.createVerticalStrut(10));
        JLabel hdr = new JLabel(label);
        hdr.setFont(new Font("SansSerif", Font.BOLD, 10));
        hdr.setForeground(new Color(0x94, 0xA3, 0xB8));
        hdr.setBorder(BorderFactory.createEmptyBorder(2, 10, 4, 10));
        hdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(hdr);
    }

    private void addNavButton(JPanel container, String key, String label) {
        JButton btn = new JButton(label);
        btn.setFont(UiTheme.FONT_BODY_BOLD);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setForeground(new Color(0xE2, 0xE8, 0xF0));
        btn.setBackground(UiTheme.BG_SIDEBAR);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setPreferredSize(new Dimension(216, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 12));

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!key.equals(activeKey)) {
                    btn.setBackground(UiTheme.BG_SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!key.equals(activeKey)) {
                    btn.setBackground(UiTheme.BG_SIDEBAR);
                }
            }
        });
        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(3));
    }

    private void registerAuthorizedModules() {
        UserRole role = services.getSessionContext().getCurrentRole();

        registerPanel("DASHBOARD", new DashboardPanel(services));
        registerPanel("INVENTORY", new InventoryPanel(services));
        registerPanel("REQUESTS", new RequestsPanel(services));
        registerPanel("ISSUED", new IssuedItemsPanel(services));

        if (role.canManageStock()) {
            registerPanel("STOCK_IN", new StockMovementPanel(services, StockMovementPanel.Mode.STOCK_IN));
            registerPanel("STOCK_OUT", new StockMovementPanel(services, StockMovementPanel.Mode.STOCK_OUT));
        }
        if (role.canManageAssets()) {
            registerPanel("RETURNED", new ReturnedItemsPanel(services));
            registerPanel("DAMAGED", new DamagedItemsPanel(services));
        }
        if (role.canManageMasterData()) {
            registerPanel("CATEGORIES", new CategoriesPanel(services));
            registerPanel("LOCATIONS", new LocationsPanel(services));
        }
        if (role.canViewDepartmentsAndSuppliers()) {
            registerPanel("DEPARTMENTS", new DepartmentsPanel(services));
            registerPanel("SUPPLIERS", new SuppliersPanel(services));
        }
        if (role.canViewReports()) {
            registerPanel("REPORTS", new ReportsPanel(services));
        }
        if (role.canViewAuditLogs()) {
            registerPanel("AUDIT_LOGS", new AuditLogsPanel(services));
        }
        if (role.canManageUsers()) {
            registerPanel("USERS_ROLES", new UsersAndRolesPanel(services));
        }
    }

    private void registerPanel(String key, JPanel panel) {
        modulePanels.put(key, panel);
        workspacePanel.add(panel, key);
    }

    public void navigateTo(String key) {
        if (!modulePanels.containsKey(key)) {
            return;
        }
        activeKey = key;
        cardLayout.show(workspacePanel, key);

        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean selected = entry.getKey().equals(key);
            JButton btn = entry.getValue();
            btn.setBackground(selected ? UiTheme.NAVY_LIGHT : UiTheme.BG_SIDEBAR);
            btn.setForeground(selected ? Color.WHITE : new Color(0xCB, 0xD5, 0xE1));
            btn.setBorder(selected
                    ? BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 4, 0, 0, UiTheme.OCHRE_LIGHT),
                            BorderFactory.createEmptyBorder(6, 10, 6, 12)
                    )
                    : BorderFactory.createEmptyBorder(6, 14, 6, 12));
        }

        JPanel activePanel = modulePanels.get(key);
        if (activePanel instanceof RefreshablePanel refreshable) {
            refreshable.refreshData();
        }
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)
        ));

        JLabel left = new JLabel("WERABE UNIVERSITY • Inventory Management System (Java Swing Desktop Client)");
        left.setFont(UiTheme.FONT_SMALL);
        left.setForeground(UiTheme.TEXT_MUTED);

        JLabel right = new JLabel("Connected API: " + services.getApiClient().getBaseUrl() + "  |  Press F5 to Refresh");
        right.setFont(UiTheme.FONT_SMALL);
        right.setForeground(UiTheme.TEXT_MUTED);

        footer.add(left, BorderLayout.WEST);
        footer.add(right, BorderLayout.EAST);
        return footer;
    }

    private void performLogout(boolean confirm) {
        if (confirm) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Sign out of Werabe University Inventory Management System?",
                    "Confirm Logout",
                    JOptionPane.YES_NO_OPTION
            );
            if (choice != JOptionPane.YES_OPTION) return;
        }

        services.getApiClient().setUnauthorizedHandler(null);
        services.getAuthService().logout();
        dispose();
        LoginFrame loginFrame = new LoginFrame(services);
        loginFrame.setVisible(true);
    }

    private void handleSessionExpired() {
        if (!sessionExpiredHandled.compareAndSet(false, true)) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(
                    this,
                    "Your session has expired or was invalidated by the server. Please sign in again.",
                    "Session Expired",
                    JOptionPane.WARNING_MESSAGE
            );
            services.getSessionContext().clear();
            services.getApiClient().setUnauthorizedHandler(null);
            dispose();
            LoginFrame loginFrame = new LoginFrame(services);
            loginFrame.setVisible(true);
        });
    }
}
