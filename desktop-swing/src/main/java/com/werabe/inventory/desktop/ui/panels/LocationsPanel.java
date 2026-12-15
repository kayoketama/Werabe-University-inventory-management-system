package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.model.LocationDto;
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
 * Storage Locations CRUD panel backed by /api/locations.
 */
public class LocationsPanel extends JPanel implements RefreshablePanel {

    private final ServiceRegistry services;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Building Name", "Room / Store #", "Campus Zone", "Description"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField buildingField = UiTheme.textField(18);
    private final JTextField roomField = UiTheme.textField(18);
    private final JTextField zoneField = UiTheme.textField(18);
    private final JTextArea descArea = new JTextArea(3, 18);

    private final JButton saveBtn = UiTheme.primaryButton("Save Location");
    private final JButton deleteBtn = UiTheme.dangerButton("Delete");
    private final JButton clearBtn = UiTheme.secondaryButton("Clear");
    private final JPanel formCard = UiTheme.createCardPanel();

    private List<LocationDto> locations = List.of();
    private Long editingId = null;

    public LocationsPanel(ServiceRegistry services) {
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
        titles.add(UiTheme.sectionTitle("Campus Storage Locations"));
        titles.add(UiTheme.subtitleLabel("Warehouses, laboratories, blocks, and storerooms across Werabe University"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_locations"));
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
        formCard.setPreferredSize(new Dimension(340, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel title = new JLabel("Location Details");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.NAVY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(UiTheme.FONT_BODY);

        gbc.gridx = 0; gbc.gridy = 0;
        fields.add(new JLabel("Building Name *:"), gbc);
        gbc.gridy = 1;
        fields.add(buildingField, gbc);
        gbc.gridy = 2;
        fields.add(new JLabel("Room / Store Number *:"), gbc);
        gbc.gridy = 3;
        fields.add(roomField, gbc);
        gbc.gridy = 4;
        fields.add(new JLabel("Campus Zone:"), gbc);
        gbc.gridy = 5;
        fields.add(zoneField, gbc);
        gbc.gridy = 6;
        fields.add(new JLabel("Description:"), gbc);
        gbc.gridy = 7;
        fields.add(new JScrollPane(descArea), gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        saveBtn.addActionListener(e -> saveLocation());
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
                () -> services.getLocationService().getAll(),
                list -> {
                    this.locations = list;
                    model.setRowCount(0);
                    for (LocationDto loc : list) {
                        model.addRow(new Object[]{
                                loc.getId(),
                                safe(loc.getBuildingName()),
                                safe(loc.getRoomNumber()),
                                safe(loc.getCampusZone()),
                                safe(loc.getDescription())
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
        if (idx < 0 || idx >= locations.size()) return;
        LocationDto loc = locations.get(idx);
        editingId = loc.getId();
        buildingField.setText(raw(loc.getBuildingName()));
        roomField.setText(raw(loc.getRoomNumber()));
        zoneField.setText(raw(loc.getCampusZone()));
        descArea.setText(raw(loc.getDescription()));
        saveBtn.setText("Update Location");
    }

    private void clearForm() {
        editingId = null;
        buildingField.setText("");
        roomField.setText("");
        zoneField.setText("");
        descArea.setText("");
        saveBtn.setText("Save Location");
        table.clearSelection();
    }

    private void saveLocation() {
        try {
            LocationDto dto = new LocationDto();
            dto.setBuildingName(InputValidator.requireNonBlank(buildingField.getText(), "Building Name"));
            dto.setRoomNumber(InputValidator.requireNonBlank(roomField.getText(), "Room Number"));
            dto.setCampusZone(zoneField.getText().trim());
            dto.setDescription(descArea.getText().trim());
            final Long id = editingId;

            saveBtn.setEnabled(false);
            SwingWorkerHelper.execute(
                    this,
                    () -> id == null
                            ? services.getLocationService().create(dto)
                            : services.getLocationService().update(id, dto),
                    saved -> {
                        saveBtn.setEnabled(true);
                        JOptionPane.showMessageDialog(this, "Location saved successfully.", "Saved", JOptionPane.INFORMATION_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Select a location from the table first.", "Selection Required", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected location?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        final Long id = editingId;
        SwingWorkerHelper.execute(
                this,
                () -> {
                    services.getLocationService().delete(id);
                    return null;
                },
                ignored -> {
                    JOptionPane.showMessageDialog(this, "Location deleted.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                },
                null
        );
    }

    private static String safe(String v) { return v == null || v.isBlank() ? "—" : v; }
    private static String raw(String v) { return v == null ? "" : v; }
}
