package com.werabe.inventory.controller;

import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.dao.SupplierDAO;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.model.StockTransaction;
import com.werabe.inventory.model.Supplier;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.service.StockService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.DateUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.List;

public class StockController {

    @FXML private TabPane stockTabPane;
    @FXML private ComboBox<Item> inItemCombo, outItemCombo;
    @FXML private ComboBox<Supplier> inSupplierCombo;
    @FXML private ComboBox<Department> outDeptCombo;
    @FXML private TextField inQtyField, inRefField, inReceivedByField, inNotesField;
    @FXML private TextField outQtyField, outRequestedByField, outApprovedByField, outPurposeField, outNotesField;
    @FXML private DatePicker inDatePicker, outDatePicker;

    @FXML private TableView<StockTransaction> txTableIn, txTableOut;
    @FXML private TableColumn<StockTransaction, String> colInType, colInItem, colInRef, colInDate, colInBy;
    @FXML private TableColumn<StockTransaction, Number> colInQty;
    @FXML private TableColumn<StockTransaction, String> colOutType, colOutItem, colOutDept, colOutPurpose, colOutDate;
    @FXML private TableColumn<StockTransaction, Number> colOutQty;

    private final StockService stockService = new StockService();
    private final InventoryService inventoryService = new InventoryService();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final DepartmentDAO departmentDAO = new DepartmentDAO();

    @FXML
    public void initialize() {
        inDatePicker.setValue(LocalDate.now());
        outDatePicker.setValue(LocalDate.now());
        if (SessionManager.getCurrentUser() != null) {
            inReceivedByField.setText(SessionManager.getCurrentUser().getFullName());
            outApprovedByField.setText(SessionManager.getCurrentUser().getFullName());
        }

        colInType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTransactionType()));
        colInItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colInQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colInRef.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReferenceNumber()));
        colInDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDateTime(d.getValue().getTransactionDate())));
        colInBy.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPerformedByName()));

        colOutType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTransactionType()));
        colOutItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colOutQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colOutDept.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        colOutPurpose.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPurpose()));
        colOutDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDateTime(d.getValue().getTransactionDate())));

        load();
    }

    public void selectTab(int index) {
        if (stockTabPane != null && index >= 0 && index < stockTabPane.getTabs().size()) {
            stockTabPane.getSelectionModel().select(index);
        }
    }

    private void load() {
        try {
            List<Item> items = inventoryService.getAllItems();
            inItemCombo.setItems(FXCollections.observableArrayList(items));
            outItemCombo.setItems(FXCollections.observableArrayList(items));
            inSupplierCombo.setItems(FXCollections.observableArrayList(supplierDAO.findAll()));
            outDeptCombo.setItems(FXCollections.observableArrayList(departmentDAO.findAll()));

            List<StockTransaction> txs = stockService.getAllTransactions();
            txTableIn.setItems(FXCollections.observableArrayList(txs));
            txTableOut.setItems(FXCollections.observableArrayList(txs));
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load stock movement history.");
        }
    }

    @FXML
    public void handleStockIn() {
        try {
            Item item = inItemCombo.getValue();
            if (item == null) {
                AlertUtil.showWarning("Validation", "Please select an inventory item.");
                return;
            }
            int qty = Integer.parseInt(inQtyField.getText().trim());
            Integer suppId = inSupplierCombo.getValue() != null ? inSupplierCombo.getValue().getSupplierId() : null;
            stockService.stockIn(item.getItemId(), qty, suppId, inRefField.getText(),
                    inDatePicker.getValue(), inReceivedByField.getText(), inNotesField.getText());
            AlertUtil.showSuccess("Stock updated successfully.");
            inQtyField.clear(); inRefField.clear(); inNotesField.clear();
            load();
        } catch (NumberFormatException ex) {
            AlertUtil.showWarning("Validation", "Please enter a valid positive integer quantity.");
        } catch (Exception ex) {
            AlertUtil.showError("Stock In Error", ex.getMessage());
        }
    }

    @FXML
    public void handleStockOut() {
        try {
            Item item = outItemCombo.getValue();
            Department dept = outDeptCombo.getValue();
            if (item == null || dept == null) {
                AlertUtil.showWarning("Validation", "Please select both an item and a destination department.");
                return;
            }
            int qty = Integer.parseInt(outQtyField.getText().trim());
            stockService.stockOut(item.getItemId(), qty, dept.getDepartmentId(),
                    outRequestedByField.getText(), outApprovedByField.getText(),
                    outDatePicker.getValue(), outPurposeField.getText(), "", outNotesField.getText());
            AlertUtil.showSuccess("Stock updated successfully.");
            outQtyField.clear(); outPurposeField.clear(); outNotesField.clear();
            load();
        } catch (NumberFormatException ex) {
            AlertUtil.showWarning("Validation", "Please enter a valid positive integer quantity.");
        } catch (Exception ex) {
            AlertUtil.showError("Stock Out Error", ex.getMessage());
        }
    }
}
