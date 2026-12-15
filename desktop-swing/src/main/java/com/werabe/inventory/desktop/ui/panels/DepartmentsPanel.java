package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.CsvExporter;
import com.werabe.inventory.desktop.util.InputValidator;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.BoxLayout;
import javax.swing.JButton;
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
 * University Departments CRUD panel backed by /api/departments.
 */
public class DepartmentsPanel extends JPanel implements RefreshablePanel {

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Code", "Department Name", "Faculty / College", "Department Head", "Contact", "Location"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField codeField = UiTheme.textField(18);
    private final JTextField nameField = UiTheme.textField(18);
    private final JTextField facultyField = UiTheme.textField(18);
    private final JTextField headField = UiTheme.textField(18);
    private final JTextField contactField = UiTheme.textField(18);
    private final JTextField locationField = UiTheme.textField(18);

    private final JButton saveBtn = UiTheme.primaryButton("Save Dept");
    private final JButton deleteBtn = UiTheme.dangerButton("Delete");
    private final JButton clearBtn = UiTheme.secondaryButton("Clear");
    private final JPanel formCard = UiTheme.createCardPanel();

    private List<DepartmentDto> departments = List.of();
    private Long editingId = null;

    public DepartmentsPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(14, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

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
        titles.add(UiTheme.sectionTitle("University Departments"));
        titles.add(UiTheme.subtitleLabel("Academic colleges, administrative offices, and custodianship units"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_departments"));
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
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        formCard.setPreferredSize(new Dimension(350, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Department Details");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int r = 0;
        addInput(fields, gbc, r++, "Department Code *:", codeField);
        addInput(fields, gbc, r++, "Department Name *:", nameField);
        addInput(fields, gbc, r++, "Faculty / College:", facultyField);
        addInput(fields, gbc, r++, "Department Head:", headField);
        addInput(fields, gbc, r++, "Contact / Phone:", contactField);
        addInput(fields, gbc, r++, "Location / Building:", locationField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        saveBtn.addActionListener(e -> saveDepartment());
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
                () -> services.getDepartmentService().getAll(),
                list -> {
                    this.departments = list;
                    model.setRowCount(0);
                    for (DepartmentDto d : list) {
                        model.addRow(new Object[]{
                                d.getId(),
                                safe(d.getCode()),
                                safe(d.getName()),
                                safe(d.getFaculty()),
                                safe(d.getHead()),
                                safe(d.getContact()),
                                safe(d.getLocation())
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
        if (idx < 0 || idx >= departments.size()) return;
        DepartmentDto d = departments.get(idx);
        editingId = d.getId();
        codeField.setText(raw(d.getCode()));
        nameField.setText(raw(d.getName()));
        facultyField.setText(raw(d.getFaculty()));
        headField.setText(raw(d.getHead()));
        contactField.setText(raw(d.getContact()));
        locationField.setText(raw(d.getLocation()));
        saveBtn.setText("Update Dept");
    }

    private void clearForm() {
        editingId = null;
        codeField.setText("");
        nameField.setText("");
        facultyField.setText("");
        headField.setText("");
        contactField.setText("");
        locationField.setText("");
        saveBtn.setText("Save Dept");
        table.clearSelection();
    }

    private void saveDepartment() {
        try {
            DepartmentDto dto = new DepartmentDto();
            dto.setCode(InputValidator.requireNonBlank(codeField.getText(), "Department Code"));
            dto.setName(InputValidator.requireNonBlank(nameField.getText(), "Department Name"));
            dto.setFaculty(facultyField.getText().trim());
            dto.setHead(headField.getText().trim());
            dto.setContact(contactField.getText().trim());
            dto.setLocation(locationField.getText().trim());
            final Long id = editingId;

            saveBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> id == null
                            ? services.getDepartmentService().create(dto)
                            : services.getDepartmentService().update(id, dto),
                    saved -> {
                        saveBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, "Department saved successfully.", "Saved", JOptionPane.INFORMATION_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Select a department from the table first.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected department?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        final Long id = editingId;
        SwingWorkerHelper.execute(
                this,
                () -> {
                    services.getDepartmentService().delete(id);
                    return null;
                },
                ignored -> {
                    JOptionPane.showMessageDialog(this, "Department deleted.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                },
                null
        );
    }

    private static String safe(String v) { return v == null || v.isBlank() ? "—" : v; }
    private static String raw(String v) { return v == null ? "" : v; }
}
