package com.werabe.inventory.desktop.ui.panels;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DashboardSummary;
import com.werabe.inventory.desktop.model.DamagedItemDto;
import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.model.InventoryRequestDto;
import com.werabe.inventory.desktop.model.IssuedItemDto;
import com.werabe.inventory.desktop.model.ItemDto;
import com.werabe.inventory.desktop.model.StockTransactionDto;
import com.werabe.inventory.desktop.model.SupplierDto;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Institutional dashboard displaying real-time KPIs, department/category charts,
 * low-stock alerts, and recent stock transactions fetched from the Spring Boot REST API.
 */
public class DashboardPanel extends JPanel implements RefreshablePanel {

    private static final class DashboardPayload {
        DashboardSummary summary;
        List<ItemDto> lowStockItems;
        List<StockTransactionDto> recentTransactions;
    }

    private final ServiceRegistry services;

    private final JLabel lblTotalItems = kpiValueLabel();
    private final JLabel lblTotalUnits = kpiValueLabel();
    private final JLabel lblAvailableItems = kpiValueLabel();
    private final JLabel lblIssuedItems = kpiValueLabel();
    private final JLabel lblLowStock = kpiValueLabel();
    private final JLabel lblOutOfStock = kpiValueLabel();
    private final JLabel lblDamagedItems = kpiValueLabel();
    private final JLabel lblDepartments = kpiValueLabel();
    private final JLabel lblSuppliers = kpiValueLabel();
    private final JLabel lblTotalValue = kpiValueLabel();

    private final BarChartPanel deptChartPanel = new BarChartPanel("Inventory Units by Department", UiTheme.NAVY);
    private final BarChartPanel categoryChartPanel = new BarChartPanel("Items by Category", UiTheme.OCHRE);

    private final DefaultTableModel lowStockModel = new DefaultTableModel(
            new String[]{"Code", "Item Name", "Category", "Qty", "Min Level", "Status"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DefaultTableModel recentTxModel = new DefaultTableModel(
            new String[]{"Date", "Type", "Item", "Qty", "Reference", "Performed By"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };

    private final JLabel statusLabel = new JLabel(" ");

    public DashboardPanel(ServiceRegistry services) {
        this.services = services;
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(UiTheme.panelPadding(18, 20, 18, 20));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBodyScroll(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UiTheme.sectionTitle("Executive Inventory Dashboard"));
        titles.add(UiTheme.subtitleLabel("Live telemetry synchronized with Werabe University Spring Boot REST API"));

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.TEXT_MUTED);
        JButton refreshBtn = UiTheme.primaryButton("Refresh Dashboard");
        refreshBtn.addActionListener(e -> {
            services.getApiClient().invalidateCache();
            refreshData();
        });
        actions.add(statusLabel);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(refreshBtn);

        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JScrollPane buildBodyScroll() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        // 2x5 KPI grid
        JPanel kpiGrid = new JPanel(new GridLayout(2, 5, 12, 12));
        kpiGrid.setOpaque(false);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        kpiGrid.add(buildKpiCard("Unique Items", lblTotalItems, UiTheme.NAVY));
        kpiGrid.add(buildKpiCard("Total Units", lblTotalUnits, UiTheme.INFO));
        kpiGrid.add(buildKpiCard("Available Items", lblAvailableItems, UiTheme.SUCCESS));
        kpiGrid.add(buildKpiCard("Issued Assets", lblIssuedItems, new Color(0x02, 0x84, 0xC7)));
        kpiGrid.add(buildKpiCard("Low Stock Alerts", lblLowStock, UiTheme.WARNING));
        kpiGrid.add(buildKpiCard("Out of Stock", lblOutOfStock, UiTheme.DANGER));
        kpiGrid.add(buildKpiCard("Damaged Items", lblDamagedItems, new Color(0x99, 0x1B, 0x1B)));
        kpiGrid.add(buildKpiCard("Departments", lblDepartments, UiTheme.NAVY_LIGHT));
        kpiGrid.add(buildKpiCard("Active Suppliers", lblSuppliers, UiTheme.OCHRE));
        kpiGrid.add(buildKpiCard("Total Value (ETB)", lblTotalValue, new Color(0x0F, 0x76, 0x6E)));

        content.add(kpiGrid);
        content.add(Box.createVerticalStrut(14));

        // Charts row
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 14, 0));
        chartsRow.setOpaque(false);
        chartsRow.setPreferredSize(new Dimension(900, 240));
        chartsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        chartsRow.add(deptChartPanel);
        chartsRow.add(categoryChartPanel);
        content.add(chartsRow);
        content.add(Box.createVerticalStrut(14));

        // Tables row
        JPanel tablesRow = new JPanel(new GridLayout(1, 2, 14, 0));
        tablesRow.setOpaque(false);
        tablesRow.setPreferredSize(new Dimension(900, 280));

        JTable lowStockTable = new JTable(lowStockModel);
        UiTheme.styleTable(lowStockTable);
        lowStockTable.getColumnModel().getColumn(5).setCellRenderer(UiTheme.statusBadgeRenderer());
        JPanel lowStockCard = createTableCard("Low Stock & Critical Alerts", lowStockTable);

        JTable txTable = new JTable(recentTxModel);
        UiTheme.styleTable(txTable);
        txTable.getColumnModel().getColumn(1).setCellRenderer(UiTheme.statusBadgeRenderer());
        JPanel txCard = createTableCard("Recent Stock Movements", txTable);

        tablesRow.add(lowStockCard);
        tablesRow.add(txCard);
        content.add(tablesRow);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BG_CANVAS);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel buildKpiCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, accentColor),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                        BorderFactory.createEmptyBorder(10, 12, 10, 12)
                )
        ));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UiTheme.FONT_SMALL);
        titleLbl.setForeground(UiTheme.TEXT_MUTED);

        valueLabel.setForeground(UiTheme.TEXT_PRIMARY);
        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createTableCard(String title, JTable table) {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 8));
        JLabel hdr = new JLabel(title);
        hdr.setFont(UiTheme.FONT_SUBTITLE);
        hdr.setForeground(UiTheme.NAVY);
        card.add(hdr, BorderLayout.NORTH);
        card.add(UiTheme.wrapTable(table), BorderLayout.CENTER);
        return card;
    }

    private static JLabel kpiValueLabel() {
        JLabel label = new JLabel("—", SwingConstants.LEFT);
        label.setFont(UiTheme.FONT_KPI);
        return label;
    }

    @Override
    public void refreshData() {
        statusLabel.setText("Loading live data...");
        SwingWorkerHelper.execute(
                this,
                this::fetchDashboardPayload,
                payload -> {
                    DashboardSummary s = payload.summary;
                    NumberFormat numFmt = NumberFormat.getNumberInstance(Locale.US);
                    lblTotalItems.setText(numFmt.format(s.getTotalItems()));
                    lblTotalUnits.setText(numFmt.format(s.getTotalUnits()));
                    lblAvailableItems.setText(numFmt.format(s.getAvailableItems()));
                    lblIssuedItems.setText(numFmt.format(s.getIssuedItems()));
                    lblLowStock.setText(numFmt.format(s.getLowStockItems()));
                    lblOutOfStock.setText(numFmt.format(s.getOutOfStockItems()));
                    lblDamagedItems.setText(numFmt.format(s.getDamagedItems()));
                    lblDepartments.setText(numFmt.format(s.getTotalDepartments()));
                    lblSuppliers.setText(numFmt.format(s.getTotalSuppliers()));

                    NumberFormat currencyFmt = NumberFormat.getNumberInstance(Locale.US);
                    currencyFmt.setMinimumFractionDigits(0);
                    currencyFmt.setMaximumFractionDigits(0);
                    lblTotalValue.setText(currencyFmt.format(s.getTotalInventoryValue()));

                    deptChartPanel.setData(s.getInventoryByDepartment());
                    categoryChartPanel.setData(s.getItemsByCategory());

                    lowStockModel.setRowCount(0);
                    for (ItemDto item : payload.lowStockItems) {
                        lowStockModel.addRow(new Object[]{
                                safe(item.getItemCode()),
                                safe(item.getItemName()),
                                safe(item.getCategoryName()),
                                item.getQuantity(),
                                item.getMinStockLevel(),
                                item.getEffectiveStatus()
                        });
                    }

                    recentTxModel.setRowCount(0);
                    int limit = Math.min(20, payload.recentTransactions.size());
                    for (int i = 0; i < limit; i++) {
                        StockTransactionDto tx = payload.recentTransactions.get(i);
                        recentTxModel.addRow(new Object[]{
                                safe(tx.getDate()),
                                safe(tx.getType()),
                                safe(tx.getItemName()),
                                tx.getQuantity(),
                                safe(tx.getReferenceNumber()),
                                safe(tx.getPerformedBy())
                        });
                    }
                    statusLabel.setText("Updated from live API");
                },
                err -> {
                    statusLabel.setText("Sync failed");
                    javax.swing.JOptionPane.showMessageDialog(
                            this,
                            err,
                            "Dashboard Error",
                            javax.swing.JOptionPane.ERROR_MESSAGE
                    );
                }
        );
    }

    private DashboardPayload fetchDashboardPayload() throws ApiException {
        DashboardPayload payload = new DashboardPayload();

        var summaryFut = SwingWorkerHelper.supplyAsync(() -> {
            try {
                return services.getDashboardService().getSummary();
            } catch (ApiException ex) {
                if (ex.getStatusCode() == 404 || ex.getStatusCode() == 403) {
                    return null;
                }
                throw ex;
            }
        });
        var itemsFut = SwingWorkerHelper.safeListAsync(() -> services.getInventoryService().getAllItems());
        var txsFut = SwingWorkerHelper.safeListAsync(() -> services.getStockService().getTransactions());

        DashboardSummary summary = SwingWorkerHelper.await(summaryFut);
        List<ItemDto> items = SwingWorkerHelper.await(itemsFut);
        List<StockTransactionDto> txs = SwingWorkerHelper.await(txsFut);

        if (summary == null) {
            summary = new DashboardSummary();
        }

        boolean needDepts = summary.getTotalDepartments() == 0;
        boolean needSuppliers = summary.getTotalSuppliers() == 0;
        boolean needIssued = summary.getIssuedItems() == 0;
        boolean needDamaged = summary.getDamagedItems() == 0;

        var deptsFut = needDepts
                ? SwingWorkerHelper.safeListAsync(() -> services.getDepartmentService().getAll())
                : java.util.concurrent.CompletableFuture.completedFuture(List.<DepartmentDto>of());
        var suppliersFut = needSuppliers
                ? SwingWorkerHelper.safeListAsync(() -> services.getSupplierService().getAll())
                : java.util.concurrent.CompletableFuture.completedFuture(List.<SupplierDto>of());
        var issuedFut = needIssued
                ? SwingWorkerHelper.safeListAsync(() -> services.getAssetLifecycleService().getIssuedItems())
                : java.util.concurrent.CompletableFuture.completedFuture(List.<IssuedItemDto>of());
        var damagedFut = needDamaged
                ? SwingWorkerHelper.safeListAsync(() -> services.getAssetLifecycleService().getDamagedItems())
                : java.util.concurrent.CompletableFuture.completedFuture(List.<DamagedItemDto>of());

        List<DepartmentDto> depts = SwingWorkerHelper.await(deptsFut);
        List<SupplierDto> suppliers = SwingWorkerHelper.await(suppliersFut);
        List<IssuedItemDto> issued = SwingWorkerHelper.await(issuedFut);
        List<DamagedItemDto> damaged = SwingWorkerHelper.await(damagedFut);

        if (!items.isEmpty()) {
            if (summary.getTotalItems() == 0) summary.setTotalItems(items.size());
            if (summary.getTotalUnits() == 0) {
                summary.setTotalUnits(items.stream().mapToInt(ItemDto::getQuantity).sum());
            }
            if (summary.getAvailableItems() == 0) {
                summary.setAvailableItems((int) items.stream().filter(i -> i.getQuantity() > i.getMinStockLevel()).count());
            }
            if (summary.getLowStockItems() == 0) {
                summary.setLowStockItems((int) items.stream().filter(i -> i.getQuantity() > 0 && i.getQuantity() <= i.getMinStockLevel()).count());
            }
            if (summary.getOutOfStockItems() == 0) {
                summary.setOutOfStockItems((int) items.stream().filter(i -> i.getQuantity() <= 0).count());
            }
            if (summary.getTotalInventoryValue().compareTo(BigDecimal.ZERO) == 0) {
                BigDecimal totalVal = items.stream()
                        .map(ItemDto::getComputedTotalValue)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                summary.setTotalInventoryValue(totalVal);
            }
            if (summary.getInventoryByDepartment().isEmpty()) {
                Map<String, Number> deptMap = new LinkedHashMap<>();
                for (ItemDto item : items) {
                    String key = item.getDepartmentName() != null && !item.getDepartmentName().isBlank()
                            ? item.getDepartmentName() : "Central Store";
                    deptMap.merge(key, item.getQuantity(), (a, b) -> a.intValue() + b.intValue());
                }
                summary.setInventoryByDepartment(deptMap);
            }
            if (summary.getItemsByCategory().isEmpty()) {
                Map<String, Number> catMap = new LinkedHashMap<>();
                for (ItemDto item : items) {
                    String key = item.getCategoryName() != null && !item.getCategoryName().isBlank()
                            ? item.getCategoryName() : "Uncategorized";
                    catMap.merge(key, 1, (a, b) -> a.intValue() + b.intValue());
                }
                summary.setItemsByCategory(catMap);
            }
        }

        if (summary.getIssuedItems() == 0 && !issued.isEmpty()) {
            summary.setIssuedItems((int) issued.stream()
                    .filter(i -> !"Returned".equalsIgnoreCase(i.getStatus()))
                    .count());
        }
        if (summary.getDamagedItems() == 0 && !damaged.isEmpty()) {
            summary.setDamagedItems(damaged.size());
        }
        if (summary.getTotalDepartments() == 0 && !depts.isEmpty()) {
            summary.setTotalDepartments(depts.size());
        }
        if (summary.getTotalSuppliers() == 0 && !suppliers.isEmpty()) {
            summary.setTotalSuppliers(suppliers.size());
        }

        payload.summary = summary;
        payload.lowStockItems = items.stream()
                .filter(i -> i.getQuantity() <= i.getMinStockLevel())
                .sorted(Comparator.comparingInt(ItemDto::getQuantity))
                .toList();
        payload.recentTransactions = txs;
        return payload;
    }

    private static String safe(String val) {
        return val == null || val.isBlank() ? "—" : val;
    }

    /**
     * Lightweight Swing Graphics2D horizontal bar chart component with zero external chart dependencies.
     */
    private static class BarChartPanel extends JPanel {
        private final String title;
        private final Color barColor;
        private Map<String, Number> data = new LinkedHashMap<>();

        BarChartPanel(String title, Color barColor) {
            this.title = title;
            this.barColor = barColor;
            setBackground(Color.WHITE);
            setBorder(UiTheme.cardBorder());
        }

        void setData(Map<String, Number> data) {
            this.data = data == null ? new LinkedHashMap<>() : new LinkedHashMap<>(data);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setFont(UiTheme.FONT_SUBTITLE);
            g2.setColor(UiTheme.NAVY);
            g2.drawString(title, 16, 28);

            if (data.isEmpty()) {
                g2.setFont(UiTheme.FONT_BODY);
                g2.setColor(UiTheme.TEXT_MUTED);
                g2.drawString("No chart data returned from API yet.", 16, 65);
                g2.dispose();
                return;
            }

            List<Map.Entry<String, Number>> entries = new ArrayList<>(data.entrySet());
            entries.sort((a, b) -> Double.compare(b.getValue().doubleValue(), a.getValue().doubleValue()));
            if (entries.size() > 6) {
                entries = entries.subList(0, 6);
            }

            double max = entries.stream().mapToDouble(e -> Math.max(0.0, e.getValue().doubleValue())).max().orElse(1.0);
            if (max <= 0) max = 1.0;

            int y = 48;
            int rowHeight = 28;
            int labelWidth = 150;
            int rightMargin = 55;
            int availableBarWidth = Math.max(60, getWidth() - labelWidth - rightMargin - 32);

            g2.setFont(UiTheme.FONT_SMALL);
            FontMetrics fm = g2.getFontMetrics();

            for (Map.Entry<String, Number> entry : entries) {
                String label = entry.getKey();
                if (label.length() > 20) {
                    label = label.substring(0, 18) + "..";
                }
                double val = Math.max(0.0, entry.getValue().doubleValue());
                int barWidth = (int) Math.round((val / max) * availableBarWidth);

                g2.setColor(UiTheme.TEXT_PRIMARY);
                g2.drawString(label, 16, y + 15);

                int barX = 16 + labelWidth;
                g2.setColor(UiTheme.BG_CANVAS);
                g2.fillRoundRect(barX, y + 3, availableBarWidth, 16, 8, 8);

                g2.setColor(barColor);
                g2.fillRoundRect(barX, y + 3, Math.max(4, barWidth), 16, 8, 8);

                String valStr = val == Math.rint(val) ? String.valueOf((long) val) : String.format("%.1f", val);
                g2.setColor(UiTheme.TEXT_SECONDARY);
                g2.drawString(valStr, barX + availableBarWidth + 8, y + 15);

                y += rowHeight;
                if (y + rowHeight > getHeight() - 10) {
                    break;
                }
            }
            g2.dispose();
        }
    }
}
