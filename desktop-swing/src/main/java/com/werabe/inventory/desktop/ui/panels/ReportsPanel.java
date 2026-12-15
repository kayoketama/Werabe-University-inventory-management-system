package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.service.ReportService;
import com.werabe.inventory.desktop.service.ReportService.ReportTableData;
import com.werabe.inventory.desktop.service.ReportService.ReportType;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.CsvExporter;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.print.PrinterException;
import java.text.MessageFormat;

/**
 * Live Reports & Analytics panel fetching live REST datasets across 12 report types
 * with CSV export and native Swing print support.
 */
public class ReportsPanel extends JPanel implements RefreshablePanel {

    private final ServiceRegistry services;
    private final JComboBox<ReportType> reportTypeCombo = new JComboBox<>(ReportType.values());
    private final DefaultTableModel model = new DefaultTableModel() {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel countLabel = UiTheme.subtitleLabel("0 rows");

    private ReportTableData currentData;

    public ReportsPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        UiTheme.styleComboBox(reportTypeCombo);
        reportTypeCombo.addActionListener(e -> refreshData());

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
        titles.add(UiTheme.sectionTitle("Institutional Reports & Exports"));
        titles.add(UiTheme.subtitleLabel("Generate live university audit, stock, custody, and procurement reports"));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton generateBtn = UiTheme.primaryButton("Generate Report");
        JButton exportBtn = UiTheme.successButton("Export CSV");
        JButton printBtn = UiTheme.secondaryButton("Print");

        generateBtn.addActionListener(e -> {
            services.getApiClient().invalidateCache();
            refreshData();
        });
        exportBtn.addActionListener(e -> exportCurrentReport());
        printBtn.addActionListener(e -> printReport());

        btns.add(generateBtn);
        btns.add(exportBtn);
        btns.add(printBtn);

        topRow.add(titles, BorderLayout.WEST);
        topRow.add(btns, BorderLayout.EAST);

        JPanel selectorCard = UiTheme.createCardPanel();
        selectorCard.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        selectorCard.add(new JLabel("Report Type:"));
        selectorCard.add(reportTypeCombo);
        selectorCard.add(Box.createHorizontalStrut(12));
        selectorCard.add(countLabel);

        wrapper.add(topRow);
        wrapper.add(Box.createVerticalStrut(10));
        wrapper.add(selectorCard);
        return wrapper;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout());
        UiTheme.styleTable(table);
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refreshData() {
        ReportType selected = (ReportType) reportTypeCombo.getSelectedItem();
        if (selected == null) return;

        SwingWorkerHelper.execute(
                this,
                () -> services.getReportService().loadReport(selected),
                data -> {
                    this.currentData = data;
                    model.setColumnIdentifiers(data.getColumns());
                    model.setRowCount(0);
                    for (String[] row : data.getRows()) {
                        model.addRow(row);
                    }
                    countLabel.setText(data.getRows().size() + " record(s)");
                },
                null
        );
    }

    private void exportCurrentReport() {
        if (currentData == null) {
            JOptionPane.showMessageDialog(this, "Generate a report first before exporting.", "No Report Data", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ReportType selected = (ReportType) reportTypeCombo.getSelectedItem();
        String name = selected == null ? "werabe_report" : "werabe_" + selected.name().toLowerCase();
        CsvExporter.exportRows(this, currentData.getColumns(), currentData.getRows(), name);
    }

    private void printReport() {
        ReportType selected = (ReportType) reportTypeCombo.getSelectedItem();
        String headerText = "WERABE UNIVERSITY — " + (selected != null ? selected.getDisplayName() : "Inventory Report");
        try {
            table.print(
                    JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat(headerText),
                    new MessageFormat("Page {0}")
            );
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Unable to print report: " + ex.getMessage(), "Print Failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}
