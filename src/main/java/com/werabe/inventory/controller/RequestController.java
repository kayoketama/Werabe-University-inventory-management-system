package com.werabe.inventory.controller;

import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.model.InventoryRequest;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.service.RequestService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.DateUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

public class RequestController {

    @FXML private TextField searchField, quantityField, purposeField, remarksField;
    @FXML private ComboBox<Department> departmentCombo;
    @FXML private ComboBox<Item> itemCombo;
    @FXML private Button approveBtn, rejectBtn, completeBtn;
    @FXML private TableView<InventoryRequest> requestTable;
    @FXML private TableColumn<InventoryRequest, Number> colId, colQty;
    @FXML private TableColumn<InventoryRequest, String> colRequester, colDepartment, colItem, colDate, colStatus, colPurpose;

    private final RequestService requestService = new RequestService();
    private final DepartmentDAO departmentDAO = new DepartmentDAO();
    private final InventoryService inventoryService = new InventoryService();
    private List<InventoryRequest> all = List.of();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getRequestId()));
        colRequester.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRequesterName()));
        colDepartment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        colItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDate(d.getValue().getRequestDate())));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getApprovalStatus()));
        colPurpose.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPurpose()));

        boolean canApprove = SessionManager.hasPermission("REQUEST_APPROVE");
        boolean canComplete = SessionManager.hasPermission("STOCK_MANAGE");
        approveBtn.setDisable(!canApprove);
        rejectBtn.setDisable(!canApprove);
        completeBtn.setDisable(!canComplete);

        searchField.textProperty().addListener((o, a, q) -> filter(q));
        load();
    }

    private void load() {
        try {
            departmentCombo.setItems(FXCollections.observableArrayList(departmentDAO.findAll()));
            itemCombo.setItems(FXCollections.observableArrayList(inventoryService.getAllItems()));
            all = requestService.getAllRequests();
            filter(searchField.getText());
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load inventory requests.");
        }
    }

    private void filter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        requestTable.setItems(FXCollections.observableArrayList(
                all.stream().filter(r -> s.isEmpty()
                        || r.getRequesterName().toLowerCase().contains(s)
                        || r.getItemName().toLowerCase().contains(s)
                        || r.getApprovalStatus().toLowerCase().contains(s)).toList()
        ));
    }

    @FXML
    public void handleSubmitRequest() {
        try {
            if (departmentCombo.getValue() == null || itemCombo.getValue() == null) {
                AlertUtil.showWarning("Validation", "Please select department and item.");
                return;
            }
            InventoryRequest req = new InventoryRequest();
            req.setDepartmentId(departmentCombo.getValue().getDepartmentId());
            req.setItemId(itemCombo.getValue().getItemId());
            req.setQuantity(Integer.parseInt(quantityField.getText().trim()));
            req.setPurpose(purposeField.getText().trim());
            req.setRemarks(remarksField.getText());

            requestService.submitRequest(req);
            AlertUtil.showSuccess("Inventory request submitted successfully.");
            quantityField.clear(); purposeField.clear(); remarksField.clear();
            load();
        } catch (NumberFormatException ex) {
            AlertUtil.showWarning("Validation", "Quantity must be a positive number.");
        } catch (Exception ex) {
            AlertUtil.showError("Request Error", ex.getMessage());
        }
    }

    @FXML
    public void handleApprove() {
        InventoryRequest sel = requestTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        try {
            requestService.approveRequest(sel.getRequestId(), "Approved by " + SessionManager.getCurrentUser().getFullName());
            AlertUtil.showSuccess("Request approved.");
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Authorization Error", ex.getMessage());
        }
    }

    @FXML
    public void handleReject() {
        InventoryRequest sel = requestTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        try {
            requestService.rejectRequest(sel.getRequestId(), "Rejected by " + SessionManager.getCurrentUser().getFullName());
            AlertUtil.showSuccess("Request rejected.");
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Authorization Error", ex.getMessage());
        }
    }

    @FXML
    public void handleComplete() {
        InventoryRequest sel = requestTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        try {
            requestService.completeRequest(sel.getRequestId());
            AlertUtil.showSuccess("Request marked completed.");
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Error", ex.getMessage());
        }
    }
}
