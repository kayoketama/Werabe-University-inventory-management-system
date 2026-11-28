package com.werabe.inventory.controller;

import com.werabe.inventory.service.ReportService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.ExportUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

public class ReportController {

    @FXML private ComboBox<String> reportTypeCombo;
    @FXML private DatePicker startDatePicker, endDatePicker;
    @FXML private Label reportSummaryLabel;
    @FXML private TableView<List<String>> reportTable;

    private final ReportService reportService = new ReportService();
    private ReportService.ReportData currentData;

    @FXML
    public void initialize() {
        reportTypeCombo.setItems(FXCollections.observableArrayList(
                "Complete Inventory Report",
                "Inventory by Department",
                "Inventory by Category",
                "Low Stock Report",
                "Out of Stock Report",
                "Stock In Report",
                "Stock Out Report",
                "Purchase Report",
                "Issued Items Report",
                "Returned Items Report",
                "Damaged Items Report",
                "Inventory Valuation Report",
                "Department Inventory Report",
                "Supplier Purchase Report",
                "Audit Log Report"
        ));
        reportTypeCombo.getSelectionModel().selectFirst();
        handleGenerate();
    }

    @FXML
    public void handleGenerate() {
        String type = reportTypeCombo.getValue();
        if (type == null) return;
        try {
            currentData = reportService.generateReport(type);
            reportTable.getColumns().clear();
            for (int i = 0; i < currentData.headers().size(); i++) {
                final int idx = i;
                TableColumn<List<String>, String> col = new TableColumn<>(currentData.headers().get(i));
                col.setCellValueFactory(cell -> {
                    List<String> row = cell.getValue();
                    return new SimpleStringProperty(idx < row.size() ? row.get(idx) : "");
                });
                col.setPrefWidth(140);
                reportTable.getColumns().add(col);
            }
            reportTable.setItems(FXCollections.observableArrayList(currentData.rows()));
            reportSummaryLabel.setText(type + " — " + currentData.rows().size() + " record(s) loaded.");
        } catch (Exception ex) {
            AlertUtil.showError("Report Error", "Unable to generate selected report.");
        }
    }

    @FXML
    public void handleExportPdf() {
        if (currentData == null) return;
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("werabe_report.pdf");
        File file = fc.showSaveDialog(reportTable.getScene().getWindow());
        if (file == null) return;
        try {
            ExportUtil.exportToPdf(file, reportTypeCombo.getValue(),
                    currentData.headers(), currentData.rows(),
                    "Total records: " + currentData.rows().size());
            AlertUtil.showSuccess("PDF report exported successfully.");
        } catch (Exception ex) {
            AlertUtil.showError("PDF Export Error", "Failed to write PDF report.");
        }
    }

    @FXML
    public void handleExportCsv() {
        if (currentData == null) return;
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("werabe_report.csv");
        File file = fc.showSaveDialog(reportTable.getScene().getWindow());
        if (file == null) return;
        try {
            ExportUtil.exportToCsv(file, currentData.headers(), currentData.rows());
            AlertUtil.showSuccess("CSV report exported successfully.");
        } catch (Exception ex) {
            AlertUtil.showError("CSV Export Error", "Failed to write CSV report.");
        }
    }

    @FXML
    public void handlePrint() {
        if (ExportUtil.printNode(reportTable)) {
            AlertUtil.showSuccess("Report sent to printer.");
        }
    }
}
