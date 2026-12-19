package com.werabe.inventory.controller;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.model.DashboardMetrics;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.model.StockTransaction;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.service.ReportService;
import com.werabe.inventory.service.StockService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.AnimationUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardController {

    private static final double KPI_WIDE_BREAKPOINT = 920.0;
    private static final double TWO_COL_BREAKPOINT = 820.0;

    @FXML private ScrollPane dashboardScroll;
    @FXML private GridPane kpiGrid, chartsGrid, tablesGrid;
    @FXML private VBox kpiCard1, kpiCard2, kpiCard3, kpiCard4, kpiCard5, kpiCard6, kpiCard7, kpiCard8;
    @FXML private VBox chartCardDept, chartCardCat, chartCardFlow, chartCardActivity;
    @FXML private VBox tableCardAlerts, tableCardTx;
    @FXML private Label lblTotalItems, lblAvailableItems, lblIssuedItems, lblLowStockItems;
    @FXML private Label lblDamagedItems, lblTotalDepartments, lblTotalSuppliers, lblTotalValue;

    @FXML private BarChart<String, Number> departmentBarChart;
    @FXML private CategoryAxis deptXAxis;
    @FXML private PieChart categoryPieChart;
    @FXML private LineChart<String, Number> stockFlowLineChart;
    @FXML private AreaChart<String, Number> activityAreaChart;

    @FXML private TableView<Item> lowStockTable;
    @FXML private TableColumn<Item, String> colAlertCode, colAlertName, colAlertStatus;
    @FXML private TableColumn<Item, Number> colAlertQty;

    @FXML private TableView<StockTransaction> recentTxTable;
    @FXML private TableColumn<StockTransaction, String> colTxType, colTxItem, colTxRef;
    @FXML private TableColumn<StockTransaction, Number> colTxQty;

    private final ReportService reportService = new ReportService();
    private final InventoryService inventoryService = new InventoryService();
    private final StockService stockService = new StockService();
    private MainLayoutController layoutController;
    private boolean kpiIsWide = true;
    private boolean panelsAreTwoCol = true;

    public void setLayoutController(MainLayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        for (VBox card : List.of(kpiCard1, kpiCard2, kpiCard3, kpiCard4, kpiCard5, kpiCard6, kpiCard7, kpiCard8)) {
            AnimationUtil.attachHoverElevation(card);
        }
        setupTables();
        setupResponsiveReflow();
        loadDashboardAsync();
    }

    private void setupTables() {
        colAlertCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemCode()));
        colAlertName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colAlertQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colAlertStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        lowStockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        colTxType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTransactionType()));
        colTxItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colTxQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colTxRef.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReferenceNumber()));
        recentTxTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void setupResponsiveReflow() {
        if (dashboardScroll == null) {
            return;
        }
        dashboardScroll.widthProperty().addListener((obs, oldW, newW) -> applyResponsiveLayout(newW.doubleValue()));
    }

    private void applyResponsiveLayout(double width) {
        if (width <= 0) {
            return;
        }
        boolean wideKpi = width >= KPI_WIDE_BREAKPOINT;
        if (wideKpi != kpiIsWide && kpiGrid != null) {
            kpiIsWide = wideKpi;
            reflowGrid(
                    kpiGrid,
                    List.of(kpiCard1, kpiCard2, kpiCard3, kpiCard4, kpiCard5, kpiCard6, kpiCard7, kpiCard8),
                    wideKpi ? 4 : 2
            );
        }

        boolean twoCol = width >= TWO_COL_BREAKPOINT;
        if (twoCol != panelsAreTwoCol) {
            panelsAreTwoCol = twoCol;
            if (chartsGrid != null) {
                reflowGrid(chartsGrid, List.of(chartCardDept, chartCardCat, chartCardFlow, chartCardActivity), twoCol ? 2 : 1);
            }
            if (tablesGrid != null) {
                reflowGrid(tablesGrid, List.of(tableCardAlerts, tableCardTx), twoCol ? 2 : 1);
            }
        }
    }

    private void reflowGrid(GridPane grid, List<VBox> cards, int columns) {
        grid.getColumnConstraints().clear();
        double pct = 100.0 / columns;
        for (int i = 0; i < columns; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(pct);
            cc.setHgrow(Priority.ALWAYS);
            cc.setMinWidth(0);
            grid.getColumnConstraints().add(cc);
        }
        for (int idx = 0; idx < cards.size(); idx++) {
            VBox card = cards.get(idx);
            GridPane.setColumnIndex(card, idx % columns);
            GridPane.setRowIndex(card, idx / columns);
        }
    }

    private void loadDashboardAsync() {
        Task<DashboardBundle> task = new Task<>() {
            @Override
            protected DashboardBundle call() throws Exception {
                DashboardMetrics metrics = reportService.getDashboardMetrics();
                List<Item> lowStock = inventoryService.getLowStockItems();
                List<StockTransaction> tx = stockService.getAllTransactions();
                return new DashboardBundle(metrics, lowStock, tx.stream().limit(10).toList());
            }
        };

        task.setOnSucceeded(e -> renderBundle(task.getValue()));
        task.setOnFailed(e -> AlertUtil.showError("Dashboard Error",
                DatabaseConnection.formatDiagnosticMessage(task.getException())));
        new Thread(task, "wru-dashboard-loader").start();
    }

    private void renderBundle(DashboardBundle bundle) {
        DashboardMetrics m = bundle.metrics();
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);

        lblTotalItems.setText(String.valueOf(m.getTotalItems()));
        lblAvailableItems.setText(String.valueOf(m.getAvailableItems()));
        lblIssuedItems.setText(String.valueOf(m.getIssuedItems()));
        lblLowStockItems.setText(String.valueOf(m.getLowStockItems()));
        lblDamagedItems.setText(String.valueOf(m.getDamagedItems()));
        lblTotalDepartments.setText(String.valueOf(m.getTotalDepartments()));
        lblTotalSuppliers.setText(String.valueOf(m.getTotalSuppliers()));
        lblTotalValue.setText(nf.format(m.getTotalInventoryValue()));

        if (deptXAxis != null) {
            deptXAxis.setTickLabelGap(4);
            deptXAxis.setTickLabelRotation(-35);
        }
        XYChart.Series<String, Number> deptSeries = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : m.getInventoryByDepartment().entrySet()) {
            String fullName = entry.getKey() != null ? entry.getKey() : "Unknown";
            String shortLabel = shortenLabel(fullName, 14);
            XYChart.Data<String, Number> point = new XYChart.Data<>(shortLabel, entry.getValue());
            deptSeries.getData().add(point);
            point.nodeProperty().addListener((obs, oldNode, newNode) ->
                    installTooltip(newNode, fullName + ": " + entry.getValue() + " units"));
        }
        departmentBarChart.getData().setAll(deptSeries);
        for (XYChart.Data<String, Number> point : deptSeries.getData()) {
            installTooltip(point.getNode(), point.getXValue() + ": " + point.getYValue() + " units");
        }

        double totalCat = m.getItemsByCategory().values().stream().mapToDouble(Integer::doubleValue).sum();
        List<PieChart.Data> pieData = m.getItemsByCategory().entrySet().stream()
                .map(en -> new PieChart.Data(shortenLabel(en.getKey(), 20), en.getValue()))
                .toList();
        categoryPieChart.setData(FXCollections.observableArrayList(pieData));
        int idx = 0;
        for (Map.Entry<String, Integer> en : m.getItemsByCategory().entrySet()) {
            PieChart.Data slice = pieData.get(idx++);
            double pct = totalCat > 0 ? (en.getValue() * 100.0 / totalCat) : 0.0;
            String tip = en.getKey() + ": " + en.getValue() + String.format(" (%.1f%%)", pct);
            slice.nodeProperty().addListener((obs, oldN, newN) -> installTooltip(newN, tip));
            installTooltip(slice.getNode(), tip);
        }

        XYChart.Series<String, Number> inSeries = new XYChart.Series<>();
        inSeries.setName("Stock In");
        m.getStockInMonthly().forEach((k, v) -> inSeries.getData().add(new XYChart.Data<>(k, v)));

        XYChart.Series<String, Number> outSeries = new XYChart.Series<>();
        outSeries.setName("Stock Out");
        m.getStockOutMonthly().forEach((k, v) -> outSeries.getData().add(new XYChart.Data<>(k, v)));

        stockFlowLineChart.getData().setAll(inSeries, outSeries);

        XYChart.Series<String, Number> actSeries = new XYChart.Series<>();
        actSeries.setName("Total Volume");
        m.getStockInMonthly().forEach((k, v) -> {
            int out = m.getStockOutMonthly().getOrDefault(k, 0);
            actSeries.getData().add(new XYChart.Data<>(k, v + out));
        });
        activityAreaChart.getData().setAll(actSeries);

        lowStockTable.setItems(FXCollections.observableArrayList(bundle.lowStock()));
        recentTxTable.setItems(FXCollections.observableArrayList(bundle.recentTx()));

        if (dashboardScroll != null) {
            applyResponsiveLayout(dashboardScroll.getWidth());
        }
    }

    private void installTooltip(Node node, String text) {
        if (node != null) {
            Tooltip.install(node, new Tooltip(text));
        }
    }

    private static String shortenLabel(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        String clean = text.trim();
        if (clean.length() <= maxLen) {
            return clean;
        }
        return clean.substring(0, Math.max(1, maxLen - 1)).trim() + "…";
    }

    @FXML public void quickAddItem() { if (layoutController != null) layoutController.openInventory(); }
    @FXML public void quickStockIn() { if (layoutController != null) layoutController.openStockIn(); }
    @FXML public void quickIssueItem() { if (layoutController != null) layoutController.openIssuedItems(); }

    private record DashboardBundle(DashboardMetrics metrics, List<Item> lowStock, List<StockTransaction> recentTx) {}
}
