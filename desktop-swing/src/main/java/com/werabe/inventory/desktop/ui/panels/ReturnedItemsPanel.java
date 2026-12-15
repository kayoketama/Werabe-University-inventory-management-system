package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.IssuedItemDto;
import com.werabe.inventory.desktop.model.ReturnedItemDto;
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
 * Returned Items intake panel backed by /api/returned-items.
 */
public class ReturnedItemsPanel extends JPanel implements RefreshablePanel {

    private static final class ReturnedBundle {
        List<ReturnedItemDto> returned = List.of();
        List<IssuedItemDto> issued = List.of();
    }

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Issue #", "Item", "Returned By", "Return Date", "Cond. Before", "Cond. After", "Remarks"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JComboBox<IssuedItemDto> issuedCombo = new JComboBox<>();
    private final JTextField returnedByField = UiTheme.textField(18);
    private final JTextField returnDateField = UiTheme.textField(14);
    private final JComboBox<String> condBeforeCombo = new JComboBox<>(new String[]{"Good", "New", "Fair"});
    private final JComboBox<String> condAfterCombo = new JComboBox<>(new String[]{"Good", "Fair", "Needs Repair", "Damaged"});
    private final JTextArea remarksArea = new JTextArea(3, 18);
    private final JButton recordBtn = UiTheme.successButton("Record Return");
    private final JPanel formCard = UiTheme.createCardPanel();

    public ReturnedItemsPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(14, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(issuedCombo);
        UiTheme.styleComboBox(condBeforeCombo);
        UiTheme.styleComboBox(condAfterCombo);
        returnDateField.setText(LocalDate.now().toString());

        issuedCombo.addActionListener(e -> {
            IssuedItemDto sel = (IssuedItemDto) issuedCombo.getSelectedItem();
            if (sel != null && sel.getEmployeeName() != null) {
                returnedByField.setText(sel.getEmployeeName());
            }
        });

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
        titles.add(UiTheme.sectionTitle("Returned Assets"));
        titles.add(UiTheme.subtitleLabel("Check returned university assets back into inventory and verify condition"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_returned_items"));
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
        table.getColumnModel().getColumn(1).setMaxWidth(65);
        table.getColumnModel().getColumn(6).setCellRenderer(UiTheme.statusBadgeRenderer());
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        formCard.setPreferredSize(new Dimension(350, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Record Asset Return");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        remarksArea.setLineWrap(true);
        remarksArea.setWrapStyleWord(true);
        remarksArea.setFont(UiTheme.FONT_BODY);

        int r = 0;
        addField(fields, gbc, r++, "Issued Record *:", issuedCombo);
        addField(fields, gbc, r++, "Returned By *:", returnedByField);
        addField(fields, gbc, r++, "Return Date *:", returnDateField);
        addField(fields, gbc, r++, "Condition Before:", condBeforeCombo);
        addField(fields, gbc, r++, "Condition After:", condAfterCombo);
        addField(fields, gbc, r++, "Inspection Remarks:", new JScrollPane(remarksArea));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        recordBtn.addActionListener(e -> submitReturn());
        btns.add(recordBtn);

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
                    var returnedFut = SwingWorkerHelper.safeListAsync(() -> services.getAssetLifecycleService().getReturnedItems());
                    var issuedFut = SwingWorkerHelper.safeListAsync(() -> services.getAssetLifecycleService().getIssuedItems());

                    ReturnedBundle b = new ReturnedBundle();
                    b.returned = SwingWorkerHelper.await(returnedFut);
                    b.issued = SwingWorkerHelper.await(issuedFut);
                    return b;
                },
                b -> {
                    issuedCombo.removeAllItems();
                    for (IssuedItemDto issued : b.issued) {
                        if (!"Returned".equalsIgnoreCase(issued.getStatus())) {
                            issuedCombo.addItem(issued);
                        }
                    }

                    model.setRowCount(0);
                    for (ReturnedItemDto r : b.returned) {
                        model.addRow(new Object[]{
                                r.getId(),
                                r.getIssueId(),
                                safe(r.getItemName()),
                                safe(r.getReturnedBy()),
                                safe(r.getReturnDate()),
                                safe(r.getConditionBefore()),
                                safe(r.getConditionAfter()),
                                safe(r.getRemarks())
                        });
                    }
                },
                null
        );
    }

    private void submitReturn() {
        try {
            IssuedItemDto issued = (IssuedItemDto) issuedCombo.getSelectedItem();
            if (issued == null || issued.getId() == null) {
                throw new IllegalArgumentException("Please select an active issued asset record.");
            }
            String returnedBy = InputValidator.requireNonBlank(returnedByField.getText(), "Returned By");
            String returnDate = InputValidator.requireNonBlank(returnDateField.getText(), "Return Date");

            ReturnedItemDto dto = new ReturnedItemDto();
            dto.setIssueId(issued.getId());
            dto.setItemId(issued.getItemId());
            dto.setItemName(issued.getItemName());
            dto.setReturnedByEmployeeId(issued.getEmployeeId());
            dto.setReturnedBy(returnedBy);
            dto.setReturnDate(returnDate);
            dto.setConditionBefore((String) condBeforeCombo.getSelectedItem());
            dto.setConditionAfter((String) condAfterCombo.getSelectedItem());
            dto.setRemarks(remarksArea.getText().trim());

            recordBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> services.getAssetLifecycleService().recordReturn(dto),
                    saved -> {
                        recordBtn.setEnabled(true);
                        remarksArea.setText("");
                        JOptionPane.showMessageDialog(this, "Asset return recorded.", "Returned", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                    },
                    err -> {
                        recordBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, err, "Return Failed", JOptionPane.ERROR_MESSAGE);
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
