package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.auth.UserRole;
import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.model.RolePermissionDto;
import com.werabe.inventory.desktop.model.UserDto;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.CsvExporter;
import com.werabe.inventory.desktop.util.InputValidator;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Administrative User Management & RBAC Roles/Permissions viewer backed by
 * /api/users and /api/roles.
 */
public class UsersAndRolesPanel extends JPanel implements RefreshablePanel {

    private static final class UsersBundle {
        List<UserDto> users = List.of();
        List<DepartmentDto> departments = List.of();
        List<RolePermissionDto> roles = List.of();
    }

    private final ServiceRegistry services;

    private final DefaultTableModel usersModel = new DefaultTableModel(
            new String[]{"ID", "Username", "Full Name", "Email", "Phone", "Department", "Role", "Status", "Last Login"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable usersTable = new JTable(usersModel);

    private final DefaultTableModel rolesModel = new DefaultTableModel(
            new String[]{"Role", "Description", "Granted Permissions"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable rolesTable = new JTable(rolesModel);

    private final JTextField usernameField = UiTheme.textField(18);
    private final JPasswordField passwordField = UiTheme.passwordField(18);
    private final JTextField fullNameField = UiTheme.textField(18);
    private final JTextField emailField = UiTheme.textField(18);
    private final JTextField phoneField = UiTheme.textField(18);
    private final JComboBox<DepartmentDto> deptCombo = new JComboBox<>();
    private final JComboBox<UserRole> roleCombo = new JComboBox<>(UserRole.values());
    private final JComboBox<String> statusCombo = new JComboBox<>(new String[]{"Active", "Inactive"});

    private final JButton saveBtn = UiTheme.primaryButton("Create User");
    private final JButton deleteBtn = UiTheme.dangerButton("Delete User");
    private final JButton clearBtn = UiTheme.secondaryButton("Clear");
    private final JPanel userFormCard = UiTheme.createCardPanel();

    private List<UserDto> users = List.of();
    private Long editingUserId = null;

    public UsersAndRolesPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(deptCombo);
        UiTheme.styleComboBox(roleCombo);
        UiTheme.styleComboBox(statusCombo);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);

        usersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) populateFormFromSelection();
        });
        applyRolePermissions();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UiTheme.sectionTitle("Users & Role-Based Access Control"));
        titles.add(UiTheme.subtitleLabel("Manage university accounts, roles, and institutional permissions (ADMIN only)"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export Users CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, usersTable, "werabe_users"));
        refreshBtn.addActionListener(e -> {
            services.getApiClient().invalidateCache();
            refreshData();
        });
        btns.add(exportBtn);
        btns.add(refreshBtn);

        header.add(titles, BorderLayout.WEST);
        header.add(btns, BorderLayout.EAST);
        return header;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BODY_BOLD);

        // Tab 1: Users
        JPanel usersTab = new JPanel(new BorderLayout(14, 0));
        usersTab.setOpaque(false);
        usersTab.setBorder(UiTheme.panelPadding(10, 0, 0, 0));

        JPanel tableCard = UiTheme.createCardPanel();
        tableCard.setLayout(new BorderLayout());
        UiTheme.styleTable(usersTable);
        usersTable.getColumnModel().getColumn(0).setMaxWidth(55);
        usersTable.getColumnModel().getColumn(7).setCellRenderer(UiTheme.statusBadgeRenderer());
        tableCard.add(UiTheme.wrapTable(usersTable), BorderLayout.CENTER);

        usersTab.add(tableCard, BorderLayout.CENTER);
        usersTab.add(buildUserFormCard(), BorderLayout.EAST);

        // Tab 2: Roles & Permissions Matrix
        JPanel rolesTab = UiTheme.createCardPanel();
        rolesTab.setLayout(new BorderLayout(0, 8));
        UiTheme.styleTable(rolesTable);
        rolesTable.getColumnModel().getColumn(0).setPreferredWidth(180);
        rolesTable.getColumnModel().getColumn(1).setPreferredWidth(260);
        rolesTable.getColumnModel().getColumn(2).setPreferredWidth(460);
        rolesTab.add(UiTheme.wrapTable(rolesTable), BorderLayout.CENTER);

        tabs.addTab("User Accounts", usersTab);
        tabs.addTab("Roles & Permissions Matrix", rolesTab);
        return tabs;
    }

    private JPanel buildUserFormCard() {
        userFormCard.setPreferredSize(new Dimension(350, 0));
        userFormCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("User Account Editor");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int r = 0;
        addField(fields, gbc, r++, "Username *:", usernameField);
        addField(fields, gbc, r++, "Password (blank = keep existing):", passwordField);
        addField(fields, gbc, r++, "Full Name *:", fullNameField);
        addField(fields, gbc, r++, "Email *:", emailField);
        addField(fields, gbc, r++, "Phone:", phoneField);
        addField(fields, gbc, r++, "Department:", deptCombo);
        addField(fields, gbc, r++, "Role *:", roleCombo);
        addField(fields, gbc, r++, "Status:", statusCombo);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        saveBtn.addActionListener(e -> saveUser());
        clearBtn.addActionListener(e -> clearForm());
        deleteBtn.addActionListener(e -> deleteUser());
        btns.add(saveBtn);
        btns.add(clearBtn);
        btns.add(deleteBtn);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(fields, BorderLayout.CENTER);
        top.add(btns, BorderLayout.SOUTH);

        userFormCard.add(top, BorderLayout.NORTH);
        return userFormCard;
    }

    private void addField(JPanel p, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row * 2;
        p.add(new JLabel(label), gbc);
        gbc.gridy = row * 2 + 1;
        p.add(comp, gbc);
    }

    private void applyRolePermissions() {
        boolean isAdmin = services.getSessionContext().getCurrentRole().canManageUsers();
        userFormCard.setVisible(isAdmin);
    }

    @Override
    public void refreshData() {
        applyRolePermissions();
        SwingWorkerHelper.execute(
                this,
                () -> {
                    var usersFut = SwingWorkerHelper.safeListAsync(() -> services.getUserService().getAllUsers());
                    var deptsFut = SwingWorkerHelper.safeListAsync(() -> services.getDepartmentService().getAll());
                    var rolesFut = SwingWorkerHelper.safeListAsync(() -> services.getUserService().getRolesAndPermissions());

                    UsersBundle b = new UsersBundle();
                    b.users = SwingWorkerHelper.await(usersFut);
                    b.departments = SwingWorkerHelper.await(deptsFut);
                    b.roles = SwingWorkerHelper.await(rolesFut);
                    return b;
                },
                b -> {
                    this.users = b.users;
                    deptCombo.removeAllItems();
                    for (DepartmentDto d : b.departments) deptCombo.addItem(d);

                    usersModel.setRowCount(0);
                    for (UserDto u : b.users) {
                        usersModel.addRow(new Object[]{
                                u.getId(),
                                safe(u.getUsername()),
                                safe(u.getFullName()),
                                safe(u.getEmail()),
                                safe(u.getPhone()),
                                safe(u.getDepartmentName()),
                                safe(u.getRole()),
                                safe(u.getStatus() == null ? "Active" : u.getStatus()),
                                safe(u.getLastLogin())
                        });
                    }

                    rolesModel.setRowCount(0);
                    for (RolePermissionDto rp : b.roles) {
                        String perms = rp.getPermissions() == null ? "—" : String.join(", ", rp.getPermissions());
                        rolesModel.addRow(new Object[]{
                                safe(rp.getRoleName()),
                                safe(rp.getDescription()),
                                perms
                        });
                    }
                    clearForm();
                },
                null
        );
    }

    private void populateFormFromSelection() {
        int viewRow = usersTable.getSelectedRow();
        if (viewRow < 0) return;
        int idx = usersTable.convertRowIndexToModel(viewRow);
        if (idx < 0 || idx >= users.size()) return;
        UserDto u = users.get(idx);
        editingUserId = u.getId();
        usernameField.setText(raw(u.getUsername()));
        passwordField.setText("");
        fullNameField.setText(raw(u.getFullName()));
        emailField.setText(raw(u.getEmail()));
        phoneField.setText(raw(u.getPhone()));
        roleCombo.setSelectedItem(UserRole.fromString(u.getRole()));
        statusCombo.setSelectedItem(u.getStatus() != null ? u.getStatus() : "Active");
        if (u.getDepartmentId() != null) {
            for (int i = 0; i < deptCombo.getItemCount(); i++) {
                if (u.getDepartmentId().equals(deptCombo.getItemAt(i).getId())) {
                    deptCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        saveBtn.setText("Update User");
    }

    private void clearForm() {
        editingUserId = null;
        usernameField.setText("");
        passwordField.setText("");
        fullNameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        roleCombo.setSelectedItem(UserRole.STAFF);
        statusCombo.setSelectedItem("Active");
        saveBtn.setText("Create User");
        usersTable.clearSelection();
    }

    private void saveUser() {
        try {
            UserDto dto = new UserDto();
            dto.setUsername(InputValidator.requireNonBlank(usernameField.getText(), "Username"));
            String pwd = new String(passwordField.getPassword()).trim();
            if (editingUserId == null && pwd.isEmpty()) {
                throw new IllegalArgumentException("Password is required when creating a new user.");
            }
            if (!pwd.isEmpty()) {
                dto.setPassword(pwd);
            }
            dto.setFullName(InputValidator.requireNonBlank(fullNameField.getText(), "Full Name"));
            dto.setEmail(InputValidator.requireNonBlank(emailField.getText(), "Email"));
            dto.setPhone(phoneField.getText().trim());
            UserRole selectedRole = (UserRole) roleCombo.getSelectedItem();
            dto.setRole(selectedRole != null ? selectedRole.name() : UserRole.STAFF.name());
            dto.setStatus((String) statusCombo.getSelectedItem());
            DepartmentDto dept = (DepartmentDto) deptCombo.getSelectedItem();
            if (dept != null) {
                dto.setDepartmentId(dept.getId());
                dto.setDepartmentName(dept.getName());
            }

            final Long id = editingUserId;
            saveBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> id == null
                            ? services.getUserService().createUser(dto)
                            : services.getUserService().updateUser(id, dto),
                    saved -> {
                        saveBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, "User account saved successfully.", "Saved", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                    },
                    err -> {
                        saveBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, err, "Save Failed", JOptionPane.ERROR_MESSAGE);
                    }
            );
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void deleteUser() {
        if (editingUserId == null) {
            JOptionPane.showMessageDialog(this, "Select a user from the table first.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected user account?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        final Long id = editingUserId;
        SwingWorkerHelper.execute(
                this,
                () -> {
                    services.getUserService().deleteUser(id);
                    return null;
                },
                ignored -> {
                    JOptionPane.showMessageDialog(this, "User deleted.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                },
                null
        );
    }

    private <T> List<T> safeList(SwingWorkerHelper.ApiSupplier<List<T>> call) throws ApiException {
        try {
            return call.get();
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 403 || ex.getStatusCode() == 404) return List.of();
            throw ex;
        }
    }

    private static String safe(String v) { return v == null || v.isBlank() ? "—" : v; }
    private static String raw(String v) { return v == null ? "" : v; }
}
