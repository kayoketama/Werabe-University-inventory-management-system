package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.auth.UserRole;
import com.werabe.inventory.desktop.model.CategoryDto;
import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.model.ItemDto;
import com.werabe.inventory.desktop.model.LocationDto;
import com.werabe.inventory.desktop.model.SupplierDto;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.CsvExporter;
import com.werabe.inventory.desktop.util.InputValidator;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Full Inventory Items directory with live search, category/department/status filtering,
 * role-gated Add/Edit/Delete modal dialogs, and CSV export.
 */
public class InventoryPanel extends JPanel implements RefreshablePanel {

    private static final class InventoryDataBundle {
        List<ItemDto> items = List.of();
        List<CategoryDto> categories = List.of();
        List<DepartmentDto> departments = List.of();
        List<SupplierDto> suppliers = List.of();
        List<LocationDto> locations = List.of();
    }

    private final ServiceRegistry services;
    private final JTextField searchField = UiTheme.textField(20);
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JComboBox<String> departmentFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All Statuses", "Available", "Low Stock", "Out of Stock", "Damaged"}
    );

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{
                    "ID", "Code", "Item Name", "Category", "Department",
                    "Qty", "Min", "Unit", "Unit Price", "Total Value", "Location", "Status"
            },
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);

    private List<ItemDto> allItems = List.of();
    private List<ItemDto> filteredItems = List.of();
    private List<CategoryDto> categories = List.of();
    private List<DepartmentDto> departments = List.of();
    private List<SupplierDto> suppliers = List.of();
    private List<LocationDto> locations = List.of();

    private final JButton addBtn = UiTheme.primaryButton("+ Add Item");
    private final JButton editBtn = UiTheme.secondaryButton("Edit Selected");
    private final JButton deleteBtn = UiTheme.dangerButton("Delete Selected");
    private final JLabel countLabel = UiTheme.subtitleLabel("0 items");

    public InventoryPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(categoryFilter);
        UiTheme.styleComboBox(departmentFilter);
        UiTheme.styleComboBox(statusFilter);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        applyRolePermissions();
    }

    private JPanel buildTopBar() {
        JPanel wrapper = new JPanel();
        wrapper.setOpaque(false);
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UiTheme.sectionTitle("Inventory Items Catalog"));
        titles.add(UiTheme.subtitleLabel("Manage university assets, consumables, stock levels, and valuations"));

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionBtns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_inventory_items"));
        refreshBtn.addActionListener(e -> {
            services.getApiClient().invalidateCache();
            refreshData();
        });
        addBtn.addActionListener(e -> openItemDialog(null));
        editBtn.addActionListener(e -> editSelectedItem());
        deleteBtn.addActionListener(e -> deleteSelectedItem());

        actionBtns.add(exportBtn);
        actionBtns.add(refreshBtn);
        actionBtns.add(editBtn);
        actionBtns.add(deleteBtn);
        actionBtns.add(addBtn);

        titleRow.add(titles, BorderLayout.WEST);
        titleRow.add(actionBtns, BorderLayout.EAST);

        JPanel filterBar = UiTheme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filterBar.add(new JLabel("Search:"));
        filterBar.add(searchField);
        filterBar.add(new JLabel("Category:"));
        filterBar.add(categoryFilter);
        filterBar.add(new JLabel("Department:"));
        filterBar.add(departmentFilter);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(statusFilter);
        filterBar.add(Box.createHorizontalStrut(10));
        filterBar.add(countLabel);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
        categoryFilter.addActionListener(e -> applyFilters());
        departmentFilter.addActionListener(e -> applyFilters());
        statusFilter.addActionListener(e -> applyFilters());

        wrapper.add(titleRow);
        wrapper.add(Box.createVerticalStrut(10));
        wrapper.add(filterBar);
        return wrapper;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout());
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(11).setCellRenderer(UiTheme.statusBadgeRenderer());
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(5).setMaxWidth(65);
        table.getColumnModel().getColumn(6).setMaxWidth(65);
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private void applyRolePermissions() {
        UserRole role = services.getSessionContext().getCurrentRole();
        boolean canManage = role.canManageInventory();
        addBtn.setVisible(canManage);
        editBtn.setVisible(canManage);
        deleteBtn.setVisible(canManage);
    }

    @Override
    public void refreshData() {
        applyRolePermissions();
        SwingWorkerHelper.execute(
                this,
                () -> {
                    var itemsFut = SwingWorkerHelper.supplyAsync(() -> services.getInventoryService().getAllItems());
                    var catsFut = SwingWorkerHelper.safeListAsync(() -> services.getCategoryService().getAll());
                    var deptsFut = SwingWorkerHelper.safeListAsync(() -> services.getDepartmentService().getAll());
                    var supsFut = SwingWorkerHelper.safeListAsync(() -> services.getSupplierService().getAll());
                    var locsFut = SwingWorkerHelper.safeListAsync(() -> services.getLocationService().getAll());

                    InventoryDataBundle bundle = new InventoryDataBundle();
                    bundle.items = SwingWorkerHelper.await(itemsFut);
                    bundle.categories = SwingWorkerHelper.await(catsFut);
                    bundle.departments = SwingWorkerHelper.await(deptsFut);
                    bundle.suppliers = SwingWorkerHelper.await(supsFut);
                    bundle.locations = SwingWorkerHelper.await(locsFut);
                    return bundle;
                },
                bundle -> {
                    this.allItems = bundle.items;
                    this.categories = bundle.categories;
                    this.departments = bundle.departments;
                    this.suppliers = bundle.suppliers;
                    this.locations = bundle.locations;
                    populateFilterDropdowns();
                    applyFilters();
                },
                null
        );
    }

    private void populateFilterDropdowns() {
        Object prevCat = categoryFilter.getSelectedItem();
        categoryFilter.removeAllItems();
        categoryFilter.addItem("All Categories");
        for (CategoryDto c : categories) {
            if (c.getName() != null) categoryFilter.addItem(c.getName());
        }
        if (prevCat != null) categoryFilter.setSelectedItem(prevCat);

        Object prevDept = departmentFilter.getSelectedItem();
        departmentFilter.removeAllItems();
        departmentFilter.addItem("All Departments");
        for (DepartmentDto d : departments) {
            if (d.getName() != null) departmentFilter.addItem(d.getName());
        }
        if (prevDept != null) departmentFilter.setSelectedItem(prevDept);
    }

    private void applyFilters() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String catSel = categoryFilter.getSelectedItem() == null ? "All Categories" : categoryFilter.getSelectedItem().toString();
        String deptSel = departmentFilter.getSelectedItem() == null ? "All Departments" : departmentFilter.getSelectedItem().toString();
        String statusSel = statusFilter.getSelectedItem() == null ? "All Statuses" : statusFilter.getSelectedItem().toString();

        List<ItemDto> result = new ArrayList<>();
        for (ItemDto item : allItems) {
            if (!q.isEmpty()) {
                String haystack = (safe(item.getItemCode()) + " " + safe(item.getItemName()) + " "
                        + safe(item.getBarcode()) + " " + safe(item.getLocation())).toLowerCase(Locale.ROOT);
                if (!haystack.contains(q)) continue;
            }
            if (!"All Categories".equals(catSel) && !catSel.equalsIgnoreCase(safe(item.getCategoryName()))) {
                continue;
            }
            if (!"All Departments".equals(deptSel) && !deptSel.equalsIgnoreCase(safe(item.getDepartmentName()))) {
                continue;
            }
            String effStatus = item.getEffectiveStatus();
            if (!"All Statuses".equals(statusSel) && !statusSel.equalsIgnoreCase(effStatus)) {
                continue;
            }
            result.add(item);
        }

        filteredItems = result;
        tableModel.setRowCount(0);
        for (ItemDto item : filteredItems) {
            tableModel.addRow(new Object[]{
                    item.getId(),
                    safe(item.getItemCode()),
                    safe(item.getItemName()),
                    safe(item.getCategoryName()),
                    safe(item.getDepartmentName()),
                    item.getQuantity(),
                    item.getMinStockLevel(),
                    safe(item.getUnit()),
                    String.format("%.2f", item.getUnitPrice()),
                    String.format("%.2f", item.getComputedTotalValue()),
                    safe(item.getLocation()),
                    item.getEffectiveStatus()
            });
        }
        countLabel.setText(filteredItems.size() + " of " + allItems.size() + " item(s)");
    }

    private ItemDto getSelectedItem() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= filteredItems.size()) return null;
        return filteredItems.get(modelRow);
    }

    private void editSelectedItem() {
        ItemDto selected = getSelectedItem();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select an inventory item to edit.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        openItemDialog(selected);
    }

    private void deleteSelectedItem() {
        ItemDto selected = getSelectedItem();
        if (selected == null || selected.getId() == null) {
            JOptionPane.showMessageDialog(this, "Please select an inventory item to delete.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete item \"" + selected.getItemName() + "\" (" + selected.getItemCode() + ")?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        SwingWorkerHelper.execute(
                this,
                () -> {
                    services.getInventoryService().deleteItem(selected.getId());
                    return null;
                },
                ignored -> {
                    JOptionPane.showMessageDialog(this, "Item deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                },
                null
        );
    }

    private void openItemDialog(ItemDto existing) {
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, existing == null ? "Add Inventory Item" : "Edit Inventory Item", true);
        dialog.setSize(560, 620);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ColorConstants.CARD_BG);
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JTextField codeField = UiTheme.textField(20);
        JTextField nameField = UiTheme.textField(20);
        JTextField barcodeField = UiTheme.textField(20);
        JComboBox<CategoryDto> catCombo = new JComboBox<>(categories.toArray(new CategoryDto[0]));
        JComboBox<DepartmentDto> deptCombo = new JComboBox<>(departments.toArray(new DepartmentDto[0]));
        JComboBox<SupplierDto> supCombo = new JComboBox<>(suppliers.toArray(new SupplierDto[0]));
        JComboBox<LocationDto> locCombo = new JComboBox<>(locations.toArray(new LocationDto[0]));
        JTextField locationTextField = UiTheme.textField(20);
        JTextField qtyField = UiTheme.textField(10);
        JTextField minField = UiTheme.textField(10);
        JTextField maxField = UiTheme.textField(10);
        JTextField unitField = UiTheme.textField(12);
        JTextField priceField = UiTheme.textField(12);
        JComboBox<String> conditionCombo = new JComboBox<>(new String[]{"New", "Good", "Fair", "Damaged"});
        JTextArea descArea = new JTextArea(3, 20);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(UiTheme.FONT_BODY);

        UiTheme.styleComboBox(catCombo);
        UiTheme.styleComboBox(deptCombo);
        UiTheme.styleComboBox(supCombo);
        UiTheme.styleComboBox(locCombo);
        UiTheme.styleComboBox(conditionCombo);

        if (existing != null) {
            codeField.setText(safeRaw(existing.getItemCode()));
            nameField.setText(safeRaw(existing.getItemName()));
            barcodeField.setText(safeRaw(existing.getBarcode()));
            qtyField.setText(String.valueOf(existing.getQuantity()));
            minField.setText(String.valueOf(existing.getMinStockLevel()));
            maxField.setText(String.valueOf(existing.getMaxStockLevel()));
            unitField.setText(safeRaw(existing.getUnit()));
            priceField.setText(existing.getUnitPrice().toPlainString());
            locationTextField.setText(safeRaw(existing.getLocation()));
            descArea.setText(safeRaw(existing.getDescription()));
            if (existing.getCondition() != null) conditionCombo.setSelectedItem(existing.getCondition());

            selectById(catCombo, existing.getCategoryId(), CategoryDto::getId);
            selectById(deptCombo, existing.getDepartmentId(), DepartmentDto::getId);
            selectById(supCombo, existing.getSupplierId(), SupplierDto::getId);
            selectById(locCombo, existing.getLocationId(), LocationDto::getId);
        } else {
            qtyField.setText("0");
            minField.setText("5");
            maxField.setText("100");
            unitField.setText("Piece");
            priceField.setText("0.00");
        }

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addField(form, gbc, row++, "Item Code *:", codeField);
        addField(form, gbc, row++, "Item Name *:", nameField);
        addField(form, gbc, row++, "Barcode:", barcodeField);
        addField(form, gbc, row++, "Category:", catCombo);
        addField(form, gbc, row++, "Department:", deptCombo);
        addField(form, gbc, row++, "Supplier:", supCombo);
        if (!locations.isEmpty()) {
            addField(form, gbc, row++, "Stored Location:", locCombo);
        } else {
            addField(form, gbc, row++, "Location:", locationTextField);
        }
        addField(form, gbc, row++, "Quantity *:", qtyField);
        addField(form, gbc, row++, "Min Stock Level *:", minField);
        addField(form, gbc, row++, "Max Stock Level *:", maxField);
        addField(form, gbc, row++, "Unit *:", unitField);
        addField(form, gbc, row++, "Unit Price (ETB) *:", priceField);
        addField(form, gbc, row++, "Condition:", conditionCombo);
        addField(form, gbc, row++, "Description:", new JScrollPane(descArea));

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton cancelBtn = UiTheme.secondaryButton("Cancel");
        JButton saveBtn = UiTheme.primaryButton(existing == null ? "Create Item" : "Save Changes");
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                ItemDto dto = new ItemDto();
                dto.setItemCode(InputValidator.requireNonBlank(codeField.getText(), "Item Code"));
                dto.setItemName(InputValidator.requireNonBlank(nameField.getText(), "Item Name"));
                dto.setBarcode(barcodeField.getText().trim());
                dto.setQuantity(InputValidator.parseNonNegativeInt(qtyField.getText(), "Quantity"));
                dto.setMinStockLevel(InputValidator.parseNonNegativeInt(minField.getText(), "Min Stock Level"));
                dto.setMaxStockLevel(InputValidator.parseNonNegativeInt(maxField.getText(), "Max Stock Level"));
                dto.setUnit(InputValidator.requireNonBlank(unitField.getText(), "Unit"));
                BigDecimal unitPrice = InputValidator.parseNonNegativeDecimal(priceField.getText(), "Unit Price");
                dto.setUnitPrice(unitPrice);
                dto.setTotalValue(unitPrice.multiply(BigDecimal.valueOf(dto.getQuantity())));
                dto.setCondition((String) conditionCombo.getSelectedItem());
                dto.setDescription(descArea.getText().trim());

                CategoryDto selCat = (CategoryDto) catCombo.getSelectedItem();
                if (selCat != null) {
                    dto.setCategoryId(selCat.getId());
                    dto.setCategoryName(selCat.getName());
                }
                DepartmentDto selDept = (DepartmentDto) deptCombo.getSelectedItem();
                if (selDept != null) {
                    dto.setDepartmentId(selDept.getId());
                    dto.setDepartmentName(selDept.getName());
                }
                SupplierDto selSup = (SupplierDto) supCombo.getSelectedItem();
                if (selSup != null) {
                    dto.setSupplierId(selSup.getId());
                    dto.setSupplierName(selSup.getCompanyName());
                }
                if (!locations.isEmpty()) {
                    LocationDto selLoc = (LocationDto) locCombo.getSelectedItem();
                    if (selLoc != null) {
                        dto.setLocationId(selLoc.getId());
                        dto.setLocation(selLoc.toString());
                    }
                } else {
                    dto.setLocation(locationTextField.getText().trim());
                }

                saveBtn.setEnabled(false);
                SwingWorkerHelper.execute(
                        dialog,
                        () -> existing == null
                                ? services.getInventoryService().createItem(dto)
                                : services.getInventoryService().updateItem(existing.getId(), dto),
                        saved -> {
                            dialog.dispose();
                            JOptionPane.showMessageDialog(this, "Inventory item saved successfully.", "Saved", JOptionPane.INFORMATION_MESSAGE);
                            refreshData();
                        },
                        err -> {
                            saveBtn.setEnabled(true);
                            JOptionPane.showMessageDialog(dialog, err, "Save Failed", JOptionPane.ERROR_MESSAGE);
                        }
                );
            } catch (IllegalArgumentException valEx) {
                JOptionPane.showMessageDialog(dialog, valEx.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        btnBar.add(cancelBtn);
        btnBar.add(saveBtn);

        dialog.setLayout(new BorderLayout());
        dialog.add(new JScrollPane(form), BorderLayout.CENTER);
        dialog.add(btnBar, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private static void addField(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.3;
        JLabel lbl = new JLabel(label);
        lbl.setFont(UiTheme.FONT_BODY_BOLD);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        panel.add(comp, gbc);
    }

    private <T> void selectById(JComboBox<T> combo, Long targetId, java.util.function.Function<T, Long> idGetter) {
        if (targetId == null) return;
        for (int i = 0; i < combo.getItemCount(); i++) {
            T item = combo.getItemAt(i);
            if (targetId.equals(idGetter.apply(item))) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private <T> List<T> safeList(SwingWorkerHelper.ApiSupplier<List<T>> call) throws ApiException {
        try {
            return call.get();
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 403 || ex.getStatusCode() == 404) {
                return List.of();
            }
            throw ex;
        }
    }

    private static String safe(String val) {
        return val == null || val.isBlank() ? "—" : val;
    }

    private static String safeRaw(String val) {
        return val == null ? "" : val;
    }

    private static final class ColorConstants {
        static final java.awt.Color CARD_BG = java.awt.Color.WHITE;
    }
}
