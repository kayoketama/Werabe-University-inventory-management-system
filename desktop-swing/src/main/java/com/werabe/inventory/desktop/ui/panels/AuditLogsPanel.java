package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.model.AuditLogDto;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.CsvExporter;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Locale;

/**
 * Immutable Security & Activity Audit Trail panel backed by /api/audit-logs.
 */
public class AuditLogsPanel extends JPanel implements RefreshablePanel {

    private final ServiceRegistry services;
    private final JTextField searchField = UiTheme.textField(24);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Date", "Time", "Username", "Action", "Record / Entity", "Description"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    private List<AuditLogDto> logs = List.of();

    public AuditLogsPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel wrapper = new JPanel();
        wrapper.setOpaque(false);
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UiTheme.sectionTitle("Security & System Audit Logs"));
        titles.add(UiTheme.subtitleLabel("Live chronological audit trail recorded by the Spring Boot API"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        JButton refreshBtn = UiTheme.primaryButton("Refresh");
        exportBtn.addActionListener(e -> CsvExporter.exportTable(this, table, "werabe_audit_logs"));
        refreshBtn.addActionListener(e -> {
            services.getApiClient().invalidateCache();
            refreshData();
        });
        btns.add(exportBtn);
        btns.add(refreshBtn);

        topRow.add(titles, BorderLayout.WEST);
        topRow.add(btns, BorderLayout.EAST);

        JPanel filterBar = UiTheme.createCardPanel();
        filterBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filterBar.add(new JLabel("Filter logs (user, action, entity, description):"));
        filterBar.add(searchField);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { renderLogs(); }
            @Override public void removeUpdate(DocumentEvent e) { renderLogs(); }
            @Override public void changedUpdate(DocumentEvent e) { renderLogs(); }
        });

        wrapper.add(topRow);
        wrapper.add(javax.swing.Box.createVerticalStrut(10));
        wrapper.add(filterBar);
        return wrapper;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout());
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(4).setCellRenderer(UiTheme.statusBadgeRenderer());
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refreshData() {
        SwingWorkerHelper.execute(
                this,
                () -> services.getAuditService().getAuditLogs(),
                list -> {
                    this.logs = list;
                    renderLogs();
                },
                null
        );
    }

    private void renderLogs() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        model.setRowCount(0);
        for (AuditLogDto a : logs) {
            if (!q.isEmpty()) {
                String hay = (safe(a.getUsername()) + " " + safe(a.getAction()) + " "
                        + safe(a.getRecord()) + " " + safe(a.getDescription())).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            model.addRow(new Object[]{
                    a.getId(),
                    safe(a.getDate()),
                    safe(a.getTime()),
                    safe(a.getUsername()),
                    safe(a.getAction()),
                    safe(a.getRecord()),
                    safe(a.getDescription())
            });
        }
    }

    private static String safe(String v) { return v == null || v.isBlank() ? "—" : v; }
}
