package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.auth.UserRole;
import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.model.InventoryRequestDto;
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
 * Departmental Inventory Requisition workflow panel backed by /api/requests.
 * Supports submitting new requests (all roles) and Approve / Reject / Complete actions (role-gated).
 */
public class RequestsPanel extends JPanel implements RefreshablePanel {

    private static final class RequestBundle {
        List<InventoryRequestDto> requests = List.of();
        List<ItemDto> items = List.of();
        List<DepartmentDto> departments = List.of();
    }

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Requester", "Department", "Item", "Qty", "Priority", "Request Date", "Purpose", "Status"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JComboBox<ItemDto> itemCombo = new JComboBox<>();
    private final JComboBox<DepartmentDto> deptCombo = new JComboBox<>();
    private final JTextField qtyField = UiTheme.textField(10);
    private final JComboBox<String> priorityCombo = new JComboBox<>(new String[]{"Normal", "Urgent", "Low"});
    private final JTextArea purposeArea = new JTextArea(3, 18);
    private final JButton submitBtn = UiTheme.primaryButton("Submit Request");

    private final JButton approveBtn = UiTheme.successButton("Approve");
    private final JButton rejectBtn = UiTheme.dangerButton("Reject");
    private final JButton completeBtn = UiTheme.accentButton("Complete");

    private List<InventoryRequestDto> requests = List.of();

    public RequestsPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(14, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(itemCombo);
        UiTheme.styleComboBox(deptCombo);
        UiTheme.styleComboBox(priorityCombo);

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
        titles.add(UiTheme.sectionTitle("Inventory Requisitions"));
        titles.add(UiTheme.subtitleLabel("Submit item requests and manage departmental approval workflows"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_requests"));
        refreshBtn.addActionListener(e -> {
            services.getApiClient().invalidateCache();
            refreshData();
        });
        approveBtn.addActionListener(e -> handleApprove());
        rejectBtn.addActionListener(e -> handleReject());
        completeBtn.addActionListener(e -> handleComplete());

        btns.add(exportBtn);
        btns.add(refreshBtn);
        btns.add(approveBtn);
        btns.add(rejectBtn);
        btns.add(completeBtn);

        header.add(titles, BorderLayout.WEST);
        header.add(btns, BorderLayout.EAST);
        return header;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout());
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        table.getColumnModel().getColumn(4).setMaxWidth(60);
        table.getColumnModel().getColumn(8).setCellRenderer(UiTheme.statusBadgeRenderer());
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        JPanel formCard = UiTheme.createCardPanel();
        formCard.setPreferredSize(new Dimension(340, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Submit New Request");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        purposeArea.setLineWrap(true);
        purposeArea.setWrapStyleWord(true);
        purposeArea.setFont(UiTheme.FONT_BODY);

        gbc.gridx = 0; gbc.gridy = 0;
        fields.add(new JLabel("Requested Item *:"), gbc);
        gbc.gridy = 1;
        fields.add(itemCombo, gbc);
        gbc.gridy = 2;
        fields.add(new JLabel("Department *:"), gbc);
        gbc.gridy = 3;
        fields.add(deptCombo, gbc);
        gbc.gridy = 4;
        fields.add(new JLabel("Quantity *:"), gbc);
        gbc.gridy = 5;
        fields.add(qtyField, gbc);
        gbc.gridy = 6;
        fields.add(new JLabel("Priority:"), gbc);
        gbc.gridy = 7;
        fields.add(priorityCombo, gbc);
        gbc.gridy = 8;
        fields.add(new JLabel("Purpose / Justification *:"), gbc);
        gbc.gridy = 9;
        fields.add(new JScrollPane(purposeArea), gbc);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        submitBtn.addActionListener(e -> submitRequest());
        btns.add(submitBtn);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(fields, BorderLayout.CENTER);
        top.add(btns, BorderLayout.SOUTH);

        formCard.add(top, BorderLayout.NORTH);
        return formCard;
    }

    private void applyRolePermissions() {
        UserRole role = services.getSessionContext().getCurrentRole();
        approveBtn.setVisible(role.canApproveRequests());
        rejectBtn.setVisible(role.canApproveRequests());
        completeBtn.setVisible(role.canCompleteRequests());
    }

    @Override
    public void refreshData() {
        applyRolePermissions();
        SwingWorkerHelper.execute(
                this,
                () -> {
                    var reqFut = SwingWorkerHelper.safeListAsync(() -> services.getRequestService().getAll());
                    var itemsFut = SwingWorkerHelper.safeListAsync(() -> services.getInventoryService().getAllItems());
                    var deptsFut = SwingWorkerHelper.safeListAsync(() -> services.getDepartmentService().getAll());

                    RequestBundle bundle = new RequestBundle();
                    bundle.requests = SwingWorkerHelper.await(reqFut);
                    bundle.items = SwingWorkerHelper.await(itemsFut);
                    bundle.departments = SwingWorkerHelper.await(deptsFut);
                    return bundle;
                },
                bundle -> {
                    this.requests = bundle.requests;
                    itemCombo.removeAllItems();
                    for (ItemDto i : bundle.items) itemCombo.addItem(i);
                    deptCombo.removeAllItems();
                    for (DepartmentDto d : bundle.departments) deptCombo.addItem(d);

                    model.setRowCount(0);
                    for (InventoryRequestDto r : bundle.requests) {
                        model.addRow(new Object[]{
                                r.getId(),
                                safe(r.getRequesterName()),
                                safe(r.getDepartmentName()),
                                safe(r.getItemName()),
                                r.getQuantity(),
                                safe(r.getPriority()),
                                safe(r.getRequestDate()),
                                safe(r.getPurpose()),
                                safe(r.getApprovalStatus())
                        });
                    }
                },
                null
        );
    }

    private void submitRequest() {
        try {
            ItemDto item = (ItemDto) itemCombo.getSelectedItem();
            if (item == null || item.getId() == null) {
                throw new IllegalArgumentException("Please select an item.");
            }
            DepartmentDto dept = (DepartmentDto) deptCombo.getSelectedItem();
            int qty = InputValidator.parsePositiveInt(qtyField.getText(), "Quantity");
            String purpose = InputValidator.requireNonBlank(purposeArea.getText(), "Purpose");

            InventoryRequestDto req = new InventoryRequestDto();
            req.setItemId(item.getId());
            req.setItemName(item.getItemName());
            if (dept != null) {
                req.setDepartmentId(dept.getId());
                req.setDepartmentName(dept.getName());
            }
            if (services.getSessionContext().getCurrentUser() != null) {
                req.setRequesterId(services.getSessionContext().getCurrentUser().getUserId());
                req.setRequesterName(services.getSessionContext().getCurrentUser().getFullName());
            }
            req.setQuantity(qty);
            req.setPriority((String) priorityCombo.getSelectedItem());
            req.setPurpose(purpose);
            req.setRequestDate(LocalDate.now().toString());
            req.setApprovalStatus("Pending");

            submitBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> services.getRequestService().submitRequest(req),
                    saved -> {
                        submitBtn.setEnabled(true);
                        qtyField.setText("");
                        purposeArea.setText("");
                        JOptionPane.showMessageDialog(this, "Requisition submitted successfully.", "Submitted", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                    },
                    err -> {
                        submitBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, err, "Submission Failed", JOptionPane.ERROR_MESSAGE);
                    }
            );
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private InventoryRequestDto getSelectedRequest() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a request row first.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int idx = table.convertRowIndexToModel(viewRow);
        if (idx < 0 || idx >= requests.size()) return null;
        return requests.get(idx);
    }

    private void handleApprove() {
        InventoryRequestDto req = getSelectedRequest();
        if (req == null || req.getId() == null) return;
        String qtyStr = JOptionPane.showInputDialog(this, "Approved Quantity:", String.valueOf(req.getQuantity()));
        if (qtyStr == null) return;
        try {
            int approvedQty = InputValidator.parsePositiveInt(qtyStr, "Approved Quantity");
            String remarks = JOptionPane.showInputDialog(this, "Approval Remarks (optional):", "");
            SwingWorkerHelper.execute(
                    this,
                    () -> services.getRequestService().approve(req.getId(), approvedQty, remarks),
                    res -> {
                        JOptionPane.showMessageDialog(this, "Request approved.", "Approved", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                    },
                    null
            );
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleReject() {
        InventoryRequestDto req = getSelectedRequest();
        if (req == null || req.getId() == null) return;
        String remarks = JOptionPane.showInputDialog(this, "Reason for rejection:", "");
        if (remarks == null) return;
        SwingWorkerHelper.execute(
                this,
                () -> services.getRequestService().reject(req.getId(), remarks),
                res -> {
                    JOptionPane.showMessageDialog(this, "Request rejected.", "Rejected", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                },
                null
        );
    }

    private void handleComplete() {
        InventoryRequestDto req = getSelectedRequest();
        if (req == null || req.getId() == null) return;
        int confirm = JOptionPane.showConfirmDialog(this, "Mark request #" + req.getId() + " as Completed?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        SwingWorkerHelper.execute(
                this,
                () -> services.getRequestService().complete(req.getId()),
                res -> {
                    JOptionPane.showMessageDialog(this, "Request completed.", "Completed", JOptionPane.INFORMATION_MESSAGE);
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
}
