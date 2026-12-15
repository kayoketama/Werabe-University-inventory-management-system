package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DamagedItemDto;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Damaged & Lost Items reporting panel backed by /api/damaged-items.
 */
public class DamagedItemsPanel extends JPanel implements RefreshablePanel {

    private static final class DamagedBundle {
        List<DamagedItemDto> damaged = List.of();
        List<ItemDto> items = List.of();
    }

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Asset Code", "Item", "Qty", "Damage Type", "Est. Loss (ETB)", "Action Taken", "Reported By", "Date", "Status"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField assetCodeField = UiTheme.textField(18);
    private final JComboBox<ItemDto> itemCombo = new JComboBox<>();
    private final JTextField qtyField = UiTheme.textField(10);
    private final JComboBox<String> damageTypeCombo = new JComboBox<>(
            new String[]{"Physical Damage", "Electrical Fault", "Water Damage", "Wear & Tear", "Lost / Missing"}
    );
    private final JTextField estLossField = UiTheme.textField(12);
    private final JComboBox<String> actionCombo = new JComboBox<>(
            new String[]{"Under Inspection", "Sent for Repair", "Disposed / Written Off", "Replaced"}
    );
    private final JTextField dateField = UiTheme.textField(14);
    private final JTextArea descArea = new JTextArea(3, 18);
    private final JButton reportBtn = UiTheme.dangerButton("Report Damage");
    private final JPanel formCard = UiTheme.createCardPanel();

    public DamagedItemsPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(14, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(itemCombo);
        UiTheme.styleComboBox(damageTypeCombo);
        UiTheme.styleComboBox(actionCombo);
        qtyField.setText("1");
        estLossField.setText("0.00");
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
        titles.add(UiTheme.sectionTitle("Damaged & Lost Assets"));
        titles.add(UiTheme.subtitleLabel("Log damaged or lost university inventory, repair actions, and financial impact"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_damaged_items"));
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
        table.getColumnModel().getColumn(3).setMaxWidth(55);
        table.getColumnModel().getColumn(9).setCellRenderer(UiTheme.statusBadgeRenderer());
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildFormCard() {
        formCard.setPreferredSize(new Dimension(350, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Report Damage / Loss");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(UiTheme.FONT_BODY);

        int r = 0;
        addField(fields, gbc, r++, "Asset Code (optional):", assetCodeField);
        addField(fields, gbc, r++, "Inventory Item *:", itemCombo);
        addField(fields, gbc, r++, "Quantity *:", qtyField);
        addField(fields, gbc, r++, "Damage / Loss Type:", damageTypeCombo);
        addField(fields, gbc, r++, "Estimated Loss (ETB):", estLossField);
        addField(fields, gbc, r++, "Action Taken:", actionCombo);
        addField(fields, gbc, r++, "Incident Date *:", dateField);
        addField(fields, gbc, r++, "Incident Description *:", new JScrollPane(descArea));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        reportBtn.addActionListener(e -> submitReport());
        btns.add(reportBtn);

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
                    var damagedFut = SwingWorkerHelper.safeListAsync(() -> services.getAssetLifecycleService().getDamagedItems());
                    var itemsFut = SwingWorkerHelper.safeListAsync(() -> services.getInventoryService().getAllItems());

                    DamagedBundle b = new DamagedBundle();
                    b.damaged = SwingWorkerHelper.await(damagedFut);
                    b.items = SwingWorkerHelper.await(itemsFut);
                    return b;
                },
                b -> {
                    itemCombo.removeAllItems();
                    for (ItemDto i : b.items) itemCombo.addItem(i);

                    model.setRowCount(0);
                    for (DamagedItemDto d : b.damaged) {
                        model.addRow(new Object[]{
                                d.getId(),
                                safe(d.getAssetCode()),
                                safe(d.getItemName()),
                                d.getQuantity(),
                                safe(d.getDamageType()),
                                String.format("%.2f", d.getEstimatedLoss()),
                                safe(d.getActionTaken()),
                                safe(d.getReportedBy()),
                                safe(d.getDate()),
                                safe(d.getStatus() == null ? "Damaged" : d.getStatus())
                        });
                    }
                },
                null
        );
    }

    private void submitReport() {
        try {
            ItemDto item = (ItemDto) itemCombo.getSelectedItem();
            if (item == null || item.getId() == null) {
                throw new IllegalArgumentException("Please select an inventory item.");
            }
            int qty = InputValidator.parsePositiveInt(qtyField.getText(), "Quantity");
            BigDecimal estLoss = InputValidator.parseNonNegativeDecimal(estLossField.getText(), "Estimated Loss");
            String date = InputValidator.requireNonBlank(dateField.getText(), "Incident Date");
            String desc = InputValidator.requireNonBlank(descArea.getText(), "Incident Description");

            DamagedItemDto dto = new DamagedItemDto();
            dto.setAssetCode(assetCodeField.getText().trim());
            dto.setItemId(item.getId());
            dto.setItemName(item.getItemName());
            dto.setQuantity(qty);
            dto.setDamageType((String) damageTypeCombo.getSelectedItem());
            dto.setEstimatedLoss(estLoss);
            dto.setActionTaken((String) actionCombo.getSelectedItem());
            dto.setDate(date);
            dto.setDescription(desc);
            dto.setStatus("Damaged");
            if (services.getSessionContext().getCurrentUser() != null) {
                dto.setReportedBy(services.getSessionContext().getCurrentUser().getFullName());
            }

            reportBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> services.getAssetLifecycleService().reportDamage(dto),
                    saved -> {
                        reportBtn.setEnabled(true);
                        assetCodeField.setText("");
                        descArea.setText("");
                        JOptionPane.showMessageDialog(this, "Damage report recorded.", "Reported", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                    },
                    err -> {
                        reportBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, err, "Report Failed", JOptionPane.ERROR_MESSAGE);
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
