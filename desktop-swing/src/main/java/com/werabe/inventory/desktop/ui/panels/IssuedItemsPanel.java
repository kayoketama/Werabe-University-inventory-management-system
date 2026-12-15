package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.model.EmployeeDto;
import com.werabe.inventory.desktop.model.IssuedItemDto;
import com.werabe.inventory.desktop.model.ItemDto;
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
 * Issued Items custody assignment panel backed by /api/issued-items.
 */
public class IssuedItemsPanel extends JPanel implements RefreshablePanel {

    private static final class IssuedBundle {
        List<IssuedItemDto> issued = List.of();
        List<ItemDto> items = List.of();
        List<EmployeeDto> employees = List.of();
        List<DepartmentDto> departments = List.of();
    }

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Asset Code", "Item", "Employee", "Department", "Qty", "Issue Date", "Expected Return", "Status"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JComboBox<ItemDto> itemCombo = new JComboBox<>();
    private final JComboBox<EmployeeDto> employeeCombo = new JComboBox<>();
    private final JTextField employeeNameField = UiTheme.textField(18);
    private final JComboBox<DepartmentDto> deptCombo = new JComboBox<>();
    private final JTextField assetCodeField = UiTheme.textField(18);
    private final JTextField qtyField = UiTheme.textField(10);
    private final JTextField issueDateField = UiTheme.textField(14);
    private final JTextField expectedReturnField = UiTheme.textField(14);
    private final JTextArea notesArea = new JTextArea(3, 18);
    private final JButton issueBtn = UiTheme.primaryButton("Issue Asset");
    private final JPanel formCard = UiTheme.createCardPanel();

    private boolean hasEmployeesList = false;

    public IssuedItemsPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(14, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(itemCombo);
        UiTheme.styleComboBox(employeeCombo);
        UiTheme.styleComboBox(deptCombo);
        issueDateField.setText(LocalDate.now().toString());
        expectedReturnField.setText(LocalDate.now().plusMonths(6).toString());
        qtyField.setText("1");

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
        titles.add(UiTheme.sectionTitle("Issued Assets & Custody"));
        titles.add(UiTheme.subtitleLabel("Track university equipment assigned to staff and departments"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_issued_items"));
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
        table.getColumnModel().getColumn(5).setMaxWidth(55);
        table.getColumnModel().getColumn(8).setCellRenderer(UiTheme.statusBadgeRenderer());
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        formCard.setPreferredSize(new Dimension(350, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Issue Item to Custodian");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setFont(UiTheme.FONT_BODY);

        int r = 0;
        addField(fields, gbc, r++, "Asset Code / Tag:", assetCodeField);
        addField(fields, gbc, r++, "Item *:", itemCombo);
        addField(fields, gbc, r++, "Custodian Employee:", employeeCombo);
        addField(fields, gbc, r++, "Or Employee Name:", employeeNameField);
        addField(fields, gbc, r++, "Department:", deptCombo);
        addField(fields, gbc, r++, "Quantity *:", qtyField);
        addField(fields, gbc, r++, "Issue Date *:", issueDateField);
        addField(fields, gbc, r++, "Expected Return Date:", expectedReturnField);
        addField(fields, gbc, r++, "Notes:", new JScrollPane(notesArea));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        issueBtn.addActionListener(e -> issueAsset());
        btns.add(issueBtn);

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
        formCard.setVisible(services.getSessionContext().getCurrentRole().canManageAssets());
    }

    @Override
    public void refreshData() {
        applyRolePermissions();
        SwingWorkerHelper.execute(
                this,
                () -> {
                    var issuedFut = SwingWorkerHelper.safeListAsync(() -> services.getAssetLifecycleService().getIssuedItems());
                    var itemsFut = SwingWorkerHelper.safeListAsync(() -> services.getInventoryService().getAllItems());
                    var empsFut = SwingWorkerHelper.safeListAsync(() -> services.getAssetLifecycleService().getEmployees());
                    var deptsFut = SwingWorkerHelper.safeListAsync(() -> services.getDepartmentService().getAll());

                    IssuedBundle b = new IssuedBundle();
                    b.issued = SwingWorkerHelper.await(issuedFut);
                    b.items = SwingWorkerHelper.await(itemsFut);
                    b.employees = SwingWorkerHelper.await(empsFut);
                    b.departments = SwingWorkerHelper.await(deptsFut);
                    return b;
                },
                b -> {
                    itemCombo.removeAllItems();
                    for (ItemDto i : b.items) itemCombo.addItem(i);

                    employeeCombo.removeAllItems();
                    hasEmployeesList = !b.employees.isEmpty();
                    for (EmployeeDto emp : b.employees) employeeCombo.addItem(emp);
                    employeeCombo.setEnabled(hasEmployeesList);

                    deptCombo.removeAllItems();
                    for (DepartmentDto d : b.departments) deptCombo.addItem(d);

                    model.setRowCount(0);
                    for (IssuedItemDto x : b.issued) {
                        model.addRow(new Object[]{
                                x.getId(),
                                safe(x.getAssetCode()),
                                safe(x.getItemName()),
                                safe(x.getEmployeeName()),
                                safe(x.getDepartmentName()),
                                x.getQuantity(),
                                safe(x.getIssueDate()),
                                safe(x.getExpectedReturnDate()),
                                safe(x.getStatus() == null ? "Issued" : x.getStatus())
                        });
                    }
                },
                null
        );
    }

    private void issueAsset() {
        try {
            ItemDto item = (ItemDto) itemCombo.getSelectedItem();
            if (item == null || item.getId() == null) {
                throw new IllegalArgumentException("Please select an item to issue.");
            }
            int qty = InputValidator.parsePositiveInt(qtyField.getText(), "Quantity");
            String issueDate = InputValidator.requireNonBlank(issueDateField.getText(), "Issue Date");

            IssuedItemDto dto = new IssuedItemDto();
            dto.setAssetCode(assetCodeField.getText().trim());
            dto.setItemId(item.getId());
            dto.setItemName(item.getItemName());

            EmployeeDto emp = (EmployeeDto) employeeCombo.getSelectedItem();
            if (emp != null) {
                dto.setEmployeeId(emp.getId());
                dto.setEmployeeName(emp.getFullName());
            } else if (!employeeNameField.getText().trim().isEmpty()) {
                dto.setEmployeeName(employeeNameField.getText().trim());
            } else {
                throw new IllegalArgumentException("Please select or enter an employee custodian.");
            }

            DepartmentDto dept = (DepartmentDto) deptCombo.getSelectedItem();
            if (dept != null) {
                dto.setDepartmentId(dept.getId());
                dto.setDepartmentName(dept.getName());
            }
            dto.setQuantity(qty);
            dto.setIssueDate(issueDate);
            dto.setExpectedReturnDate(expectedReturnField.getText().trim());
            dto.setNotes(notesArea.getText().trim());
            dto.setStatus("Issued");

            issueBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> services.getAssetLifecycleService().issueItem(dto),
                    saved -> {
                        issueBtn.setEnabled(true);
                        assetCodeField.setText("");
                        employeeNameField.setText("");
                        notesArea.setText("");
                        JOptionPane.showMessageDialog(this, "Asset issued successfully.", "Issued", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                    },
                    err -> {
                        issueBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, err, "Issue Failed", JOptionPane.ERROR_MESSAGE);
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
