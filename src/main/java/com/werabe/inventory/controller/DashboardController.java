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
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardController {

    @FXML private VBox kpiCard1, kpiCard2, kpiCard3, kpiCard4, kpiCard5, kpiCard6, kpiCard7, kpiCard8;
    @FXML private Label lblTotalItems, lblAvailableItems, lblIssuedItems, lblLowStockItems;
    @FXML private Label lblDamagedItems, lblTotalDepartments, lblTotalSuppliers, lblTotalValue;

    @FXML private BarChart<String, Number> departmentBarChart;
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

    public void setLayoutController(MainLayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        for (VBox card : List.of(kpiCard1, kpiCard2, kpiCard3, kpiCard4, kpiCard5, kpiCard6, kpiCard7, kpiCard8)) {
            AnimationUtil.attachHoverElevation(card);
        }
        setupTables();
        loadDashboardAsync();
    }

    private void setupTables() {
        colAlertCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemCode()));
        colAlertName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colAlertQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colAlertStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        colTxType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTransactionType()));
        colTxItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colTxQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colTxRef.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReferenceNumber()));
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

        XYChart.Series<String, Number> deptSeries = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : m.getInventoryByDepartment().entrySet()) {
            deptSeries.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        departmentBarChart.getData().setAll(deptSeries);

        categoryPieChart.setData(FXCollections.observableArrayList(
                m.getItemsByCategory().entrySet().stream()
                        .map(en -> new PieChart.Data(en.getKey(), en.getValue()))
                        .toList()
        ));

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
    }

    @FXML public void quickAddItem() { if (layoutController != null) layoutController.openInventory(); }
    @FXML public void quickStockIn() { if (layoutController != null) layoutController.openStockIn(); }
    @FXML public void quickIssueItem() { if (layoutController != null) layoutController.openIssuedItems(); }

    private record DashboardBundle(DashboardMetrics metrics, List<Item> lowStock, List<StockTransaction> recentTx) {}
}
