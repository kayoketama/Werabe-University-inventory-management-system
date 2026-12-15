package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.model.ItemDto;
import com.werabe.inventory.desktop.model.StockTransactionDto;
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
import java.time.LocalDate;
import java.util.List;

/**
 * Stock In and Stock Out management panel backed by /api/stock/in, /api/stock/out,
 * and /api/stock/transactions.
 */
public class StockMovementPanel extends JPanel implements RefreshablePanel {

    public enum Mode {
        STOCK_IN("STOCK_IN", "Stock In (Receiving)", "Record incoming deliveries and replenish central warehouse stock"),
        STOCK_OUT("STOCK_OUT", "Stock Out (Dispatch)", "Record outgoing dispatches to academic and administrative departments");

        private final String txType;
        private final String title;
        private final String subtitle;

        Mode(String txType, String title, String subtitle) {
            this.txType = txType;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    private static final class StockBundle {
        List<ItemDto> items = List.of();
        List<SupplierDto> suppliers = List.of();
        List<DepartmentDto> departments = List.of();
        List<StockTransactionDto> transactions = List.of();
    }

    private final ServiceRegistry services;
    private final Mode mode;

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Date", "Type", "Item", "Qty", "Reference", "Partner / Dept", "Performed By", "Notes"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JComboBox<ItemDto> itemCombo = new JComboBox<>();
    private final JTextField qtyField = UiTheme.textField(12);
    private final JComboBox<SupplierDto> supplierCombo = new JComboBox<>();
    private final JComboBox<DepartmentDto> deptCombo = new JComboBox<>();
    private final JTextField referenceField = UiTheme.textField(18);
    private final JTextField requestedByField = UiTheme.textField(18);
    private final JTextField purposeField = UiTheme.textField(18);
    private final JTextField dateField = UiTheme.textField(14);
    private final JTextArea notesArea = new JTextArea(3, 18);
    private final JButton submitBtn;
    private final JPanel formCard = UiTheme.createCardPanel();

    public StockMovementPanel(ServiceRegistry services, Mode mode) {
        this.services = services;
        this.mode = mode;
        this.submitBtn = mode == Mode.STOCK_IN
                ? UiTheme.successButton("Record Stock In")
                : UiTheme.accentButton("Record Stock Out");

        setLayout(new BorderLayout(14, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(itemCombo);
        UiTheme.styleComboBox(supplierCombo);
        UiTheme.styleComboBox(deptCombo);
        dateField.setText(LocalDate.now().toString());

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        add(buildFormCard(), BorderLayout.EAST);

        applyRolePermissions();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UiTheme.sectionTitle(mode.title));
        titles.add(UiTheme.subtitleLabel(mode.subtitle));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_" + mode.txType.toLowerCase()));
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
        table.getColumnModel().getColumn(1).setCellRenderer(UiTheme.statusBadgeRenderer());
        table.getColumnModel().getColumn(3).setMaxWidth(65);
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        formCard.setPreferredSize(new Dimension(360, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel(mode == Mode.STOCK_IN ? "New Stock Receiving" : "New Stock Dispatch");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setFont(UiTheme.FONT_BODY);

        int r = 0;
        addField(fields, gbc, r++, "Inventory Item *:", itemCombo);
        addField(fields, gbc, r++, "Quantity *:", qtyField);
        if (mode == Mode.STOCK_IN) {
            addField(fields, gbc, r++, "Supplier:", supplierCombo);
            addField(fields, gbc, r++, "Reference / GRN #:", referenceField);
        } else {
            addField(fields, gbc, r++, "Department *:", deptCombo);
            addField(fields, gbc, r++, "Requested By:", requestedByField);
            addField(fields, gbc, r++, "Purpose:", purposeField);
        }
        addField(fields, gbc, r++, "Date (YYYY-MM-DD) *:", dateField);
        addField(fields, gbc, r++, "Notes:", new JScrollPane(notesArea));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        submitBtn.addActionListener(e -> submitTransaction());
        btns.add(submitBtn);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(fields, BorderLayout.CENTER);
        top.add(btns, BorderLayout.SOUTH);

        formCard.add(top, BorderLayout.NORTH);
        return formCard;
    }

    private void addField(JPanel p, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row * 2;
        p.add(new JLabel(label), gbc);
        gbc.gridy = row * 2 + 1;
        p.add(comp, gbc);
    }

    private void applyRolePermissions() {
        formCard.setVisible(services.getSessionContext().getCurrentRole().canManageStock());
    }

    @Override
    public void refreshData() {
        applyRolePermissions();
        SwingWorkerHelper.execute(
                this,
                () -> {
                    var itemsFut = SwingWorkerHelper.safeListAsync(() -> services.getInventoryService().getAllItems());
                    var supsFut = SwingWorkerHelper.safeListAsync(() -> services.getSupplierService().getAll());
                    var deptsFut = SwingWorkerHelper.safeListAsync(() -> services.getDepartmentService().getAll());
                    var txsFut = SwingWorkerHelper.safeListAsync(() -> services.getStockService().getTransactions());

                    StockBundle bundle = new StockBundle();
                    bundle.items = SwingWorkerHelper.await(itemsFut);
                    bundle.suppliers = SwingWorkerHelper.await(supsFut);
                    bundle.departments = SwingWorkerHelper.await(deptsFut);
                    bundle.transactions = SwingWorkerHelper.await(txsFut);
                    return bundle;
                },
                bundle -> {
                    itemCombo.removeAllItems();
                    for (ItemDto item : bundle.items) itemCombo.addItem(item);

                    supplierCombo.removeAllItems();
                    for (SupplierDto sup : bundle.suppliers) supplierCombo.addItem(sup);

                    deptCombo.removeAllItems();
                    for (DepartmentDto dept : bundle.departments) deptCombo.addItem(dept);

                    model.setRowCount(0);
                    for (StockTransactionDto tx : bundle.transactions) {
                        if (!mode.txType.equalsIgnoreCase(tx.getType())) continue;
                        String partner = mode == Mode.STOCK_IN
                                ? safe(tx.getSupplierName())
                                : safe(tx.getDepartmentName());
                        model.addRow(new Object[]{
                                safe(tx.getDate()),
                                safe(tx.getType()),
                                safe(tx.getItemName()),
                                tx.getQuantity(),
                                safe(tx.getReferenceNumber()),
                                partner,
                                safe(tx.getPerformedBy()),
                                safe(tx.getNotes())
                        });
                    }
                },
                null
        );
    }

    private void submitTransaction() {
        try {
            ItemDto selectedItem = (ItemDto) itemCombo.getSelectedItem();
            if (selectedItem == null || selectedItem.getId() == null) {
                throw new IllegalArgumentException("Please select an inventory item.");
            }
            DepartmentDto selectedDept = null;
            if (mode == Mode.STOCK_OUT) {
                selectedDept = (DepartmentDto) deptCombo.getSelectedItem();
                if (selectedDept == null || selectedDept.getId() == null) {
                    throw new IllegalArgumentException("Please select a receiving department.");
                }
            }
            final DepartmentDto finalDept = selectedDept;
            int qty = InputValidator.parsePositiveInt(qtyField.getText(), "Quantity");
            String date = InputValidator.requireNonBlank(dateField.getText(), "Date");
            String notes = notesArea.getText().trim();

            submitBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> {
                        if (mode == Mode.STOCK_IN) {
                            SupplierDto sup = (SupplierDto) supplierCombo.getSelectedItem();
                            Long supId = sup != null ? sup.getId() : null;
                            return services.getStockService().recordStockIn(
                                    selectedItem.getId(),
                                    qty,
                                    supId,
                                    referenceField.getText().trim(),
                                    date,
                                    notes
                            );
                        } else {
                            return services.getStockService().recordStockOut(
                                    selectedItem.getId(),
                                    qty,
                                    finalDept.getId(),
                                    requestedByField.getText().trim(),
                                    purposeField.getText().trim(),
                                    date,
                                    notes
                            );
                        }
                    },
                    saved -> {
                        submitBtn.setEnabled(true);
                        qtyField.setText("");
                        referenceField.setText("");
                        requestedByField.setText("");
                        purposeField.setText("");
                        notesArea.setText("");
                        JOptionPane.showMessageDialog(this, "Stock transaction recorded.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                    },
                    err -> {
                        submitBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, err, "Stock Transaction Failed", JOptionPane.ERROR_MESSAGE);
                    }
            );
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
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
}
