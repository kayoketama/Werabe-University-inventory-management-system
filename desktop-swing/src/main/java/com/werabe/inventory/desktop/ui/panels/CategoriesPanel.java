package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.model.CategoryDto;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.CsvExporter;
import com.werabe.inventory.desktop.util.InputValidator;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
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
 * Categories CRUD panel backed by /api/categories.
 */
public class CategoriesPanel extends JPanel implements RefreshablePanel {

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Category Name", "Description", "Item Count"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField nameField = UiTheme.textField(20);
    private final JTextArea descArea = new JTextArea(4, 20);
    private final JButton saveBtn = UiTheme.primaryButton("Save Category");
    private final JButton deleteBtn = UiTheme.dangerButton("Delete");
    private final JButton clearBtn = UiTheme.secondaryButton("Clear");
    private final JPanel formCard = UiTheme.createCardPanel();

    private List<CategoryDto> categories = List.of();
    private Long editingId = null;

    public CategoriesPanel(ServiceRegistry services) {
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
        titles.add(UiTheme.sectionTitle("Inventory Categories"));
        titles.add(UiTheme.subtitleLabel("Organize university assets and consumables into standardized categories"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_categories"));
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
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(3).setMaxWidth(95);
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        formCard.setPreferredSize(new Dimension(340, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Category Details");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(UiTheme.FONT_BODY);

        gbc.gridx = 0; gbc.gridy = 0;
        fields.add(new JLabel("Category Name *:"), gbc);
        gbc.gridy = 1;
        fields.add(nameField, gbc);
        gbc.gridy = 2;
        fields.add(new JLabel("Description:"), gbc);
        gbc.gridy = 3;
        fields.add(new JScrollPane(descArea), gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        saveBtn.addActionListener(e -> saveCategory());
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

    private void applyRolePermissions() {
        boolean canManage = services.getSessionContext().getCurrentRole().canManageMasterData();
        formCard.setVisible(canManage);
    }

    @Override
    public void refreshData() {
        applyRolePermissions();
        SwingWorkerHelper.execute(
                this,
                () -> services.getCategoryService().getAll(),
                list -> {
                    this.categories = list;
                    model.setRowCount(0);
                    for (CategoryDto c : list) {
                        model.addRow(new Object[]{
                                c.getId(),
                                safe(c.getName()),
                                safe(c.getDescription()),
                                c.getItemCount() == null ? "—" : c.getItemCount()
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
        if (idx < 0 || idx >= categories.size()) return;
        CategoryDto c = categories.get(idx);
        editingId = c.getId();
        nameField.setText(c.getName() == null ? "" : c.getName());
        descArea.setText(c.getDescription() == null ? "" : c.getDescription());
        saveBtn.setText("Update Category");
    }

    private void clearForm() {
        editingId = null;
        nameField.setText("");
        descArea.setText("");
        saveBtn.setText("Save Category");
        table.clearSelection();
    }

    private void saveCategory() {
        try {
            CategoryDto dto = new CategoryDto();
            dto.setName(InputValidator.requireNonBlank(nameField.getText(), "Category Name"));
            dto.setDescription(descArea.getText().trim());
            final Long id = editingId;

            saveBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> id == null
                            ? services.getCategoryService().create(dto)
                            : services.getCategoryService().update(id, dto),
                    saved -> {
                        saveBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, "Category saved successfully.", "Saved", JOptionPane.INFORMATION_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Select a category from the table first.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected category?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        final Long id = editingId;
        SwingWorkerHelper.execute(
                this,
                () -> {
                    services.getCategoryService().delete(id);
                    return null;
                },
                ignored -> {
                    JOptionPane.showMessageDialog(this, "Category deleted.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                },
                null
        );
    }

    private static String safe(String v) {
        return v == null || v.isBlank() ? "—" : v;
    }
}
