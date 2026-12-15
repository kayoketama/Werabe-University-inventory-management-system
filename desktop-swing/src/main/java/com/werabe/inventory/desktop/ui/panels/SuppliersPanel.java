package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.model.SupplierDto;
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
 * Suppliers directory & CRUD panel backed by /api/suppliers.
 */
public class SuppliersPanel extends JPanel implements RefreshablePanel {

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Company Name", "Contact Person", "Phone", "Email", "TIN", "Address", "Status"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField companyField = UiTheme.textField(18);
    private final JTextField contactField = UiTheme.textField(18);
    private final JTextField phoneField = UiTheme.textField(18);
    private final JTextField emailField = UiTheme.textField(18);
    private final JTextField tinField = UiTheme.textField(18);
    private final JTextField addressField = UiTheme.textField(18);
    private final JComboBox<String> statusCombo = new JComboBox<>(new String[]{"Active", "Inactive"});

    private final JButton saveBtn = UiTheme.primaryButton("Save Supplier");
    private final JButton deleteBtn = UiTheme.dangerButton("Delete");
    private final JButton clearBtn = UiTheme.secondaryButton("Clear");
    private final JPanel formCard = UiTheme.createCardPanel();

    private List<SupplierDto> suppliers = List.of();
    private Long editingId = null;

    public SuppliersPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(14, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));
        UiTheme.styleComboBox(statusCombo);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        add(buildFormCard(), BorderLayout.EAST);

        table.getSelectionModel().addListSelectionListener(e -> {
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
        titles.add(UiTheme.sectionTitle("Approved Suppliers"));
        titles.add(UiTheme.subtitleLabel("University vendors, TIN records, and procurement contacts"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_suppliers"));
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

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout());
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        table.getColumnModel().getColumn(7).setCellRenderer(UiTheme.statusBadgeRenderer());
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        formCard.setPreferredSize(new Dimension(350, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Supplier Details");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int r = 0;
        addInput(fields, gbc, r++, "Company Name *:", companyField);
        addInput(fields, gbc, r++, "Contact Person *:", contactField);
        addInput(fields, gbc, r++, "Phone:", phoneField);
        addInput(fields, gbc, r++, "Email:", emailField);
        addInput(fields, gbc, r++, "TIN Number:", tinField);
        addInput(fields, gbc, r++, "Address:", addressField);
        gbc.gridx = 0;
        gbc.gridy = r * 2;
        fields.add(new JLabel("Status:"), gbc);
        gbc.gridy = r * 2 + 1;
        fields.add(statusCombo, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        saveBtn.addActionListener(e -> saveSupplier());
        clearBtn.addActionListener(e -> clearForm());
        deleteBtn.addActionListener(e -> deleteSelected());
        buttons.add(saveBtn);
        buttons.add(clearBtn);
        buttons.add(deleteBtn);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(fields, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);

        formCard.add(top, BorderLayout.NORTH);
        return formCard;
    }

    private void addInput(JPanel p, GridBagConstraints gbc, int row, String label, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row * 2;
        p.add(new JLabel(label), gbc);
        gbc.gridy = row * 2 + 1;
        p.add(field, gbc);
    }

    private void applyRolePermissions() {
        boolean canManage = services.getSessionContext().getCurrentRole().canManageMasterData();
        formCard.setVisible(canManage);
    }

    @Override
    public void refreshData() {
        applyRolePermissions();
        SwingWorkerHelper.execute(
                this,
                () -> services.getSupplierService().getAll(),
                list -> {
                    this.suppliers = list;
                    model.setRowCount(0);
                    for (SupplierDto s : list) {
                        model.addRow(new Object[]{
                                s.getId(),
                                safe(s.getCompanyName()),
                                safe(s.getContactPerson()),
                                safe(s.getPhone()),
                                safe(s.getEmail()),
                                safe(s.getTin()),
                                safe(s.getAddress()),
                                safe(s.getStatus() == null ? "Active" : s.getStatus())
                        });
                    }
                    clearForm();
                },
                null
        );
    }

    private void populateFormFromSelection() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int idx = table.convertRowIndexToModel(viewRow);
        if (idx < 0 || idx >= suppliers.size()) return;
        SupplierDto s = suppliers.get(idx);
        editingId = s.getId();
        companyField.setText(raw(s.getCompanyName()));
        contactField.setText(raw(s.getContactPerson()));
        phoneField.setText(raw(s.getPhone()));
        emailField.setText(raw(s.getEmail()));
        tinField.setText(raw(s.getTin()));
        addressField.setText(raw(s.getAddress()));
        statusCombo.setSelectedItem(s.getStatus() != null ? s.getStatus() : "Active");
        saveBtn.setText("Update Supplier");
    }

    private void clearForm() {
        editingId = null;
        companyField.setText("");
        contactField.setText("");
        phoneField.setText("");
        emailField.setText("");
        tinField.setText("");
        addressField.setText("");
        statusCombo.setSelectedItem("Active");
        saveBtn.setText("Save Supplier");
        table.clearSelection();
    }

    private void saveSupplier() {
        try {
            SupplierDto dto = new SupplierDto();
            dto.setCompanyName(InputValidator.requireNonBlank(companyField.getText(), "Company Name"));
            dto.setContactPerson(InputValidator.requireNonBlank(contactField.getText(), "Contact Person"));
            dto.setPhone(phoneField.getText().trim());
            dto.setEmail(emailField.getText().trim());
            dto.setTin(tinField.getText().trim());
            dto.setAddress(addressField.getText().trim());
            dto.setStatus((String) statusCombo.getSelectedItem());
            final Long id = editingId;

            saveBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> id == null
                            ? services.getSupplierService().create(dto)
                            : services.getSupplierService().update(id, dto),
                    saved -> {
                        saveBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, "Supplier saved successfully.", "Saved", JOptionPane.INFORMATION_MESSAGE);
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

    private void deleteSelected() {
        if (editingId == null) {
            JOptionPane.showMessageDialog(this, "Select a supplier from the table first.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected supplier?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        final Long id = editingId;
        SwingWorkerHelper.execute(
                this,
                () -> {
                    services.getSupplierService().delete(id);
                    return null;
                },
                ignored -> {
                    JOptionPane.showMessageDialog(this, "Supplier deleted.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                },
                null
        );
    }

    private static String safe(String v) { return v == null || v.isBlank() ? "—" : v; }
    private static String raw(String v) { return v == null ? "" : v; }
}
