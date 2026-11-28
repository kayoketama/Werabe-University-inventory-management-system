package com.werabe.inventory.controller;

import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.dao.EmployeeDAO;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.model.Employee;
import com.werabe.inventory.model.IssuedItem;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.service.IssueService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.DateUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.List;

public class IssueController {

    @FXML private TextField searchField, quantityField, notesField;
    @FXML private ComboBox<Item> itemCombo;
    @FXML private ComboBox<Employee> employeeCombo;
    @FXML private ComboBox<Department> departmentCombo;
    @FXML private DatePicker issueDatePicker, expectedReturnPicker;
    @FXML private TableView<IssuedItem> issuedTable;
    @FXML private TableColumn<IssuedItem, Number> colId, colQty;
    @FXML private TableColumn<IssuedItem, String> colItem, colEmployee, colDepartment, colIssueDate, colReturnDate, colStatus;

    private final IssueService issueService = new IssueService();
    private final InventoryService inventoryService = new InventoryService();
    private final EmployeeDAO employeeDAO = new EmployeeDAO();
    private final DepartmentDAO departmentDAO = new DepartmentDAO();
    private List<IssuedItem> all = List.of();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getIssueId()));
        colItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colEmployee.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmployeeName()));
        colDepartment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        colQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colIssueDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDate(d.getValue().getIssueDate())));
        colReturnDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDate(d.getValue().getExpectedReturnDate())));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        issueDatePicker.setValue(LocalDate.now());
        expectedReturnPicker.setValue(LocalDate.now().plusMonths(1));
        searchField.textProperty().addListener((o, a, q) -> filter(q));
        load();
    }

    private void load() {
        try {
            itemCombo.setItems(FXCollections.observableArrayList(inventoryService.getAllItems()));
            employeeCombo.setItems(FXCollections.observableArrayList(employeeDAO.findAll()));
            departmentCombo.setItems(FXCollections.observableArrayList(departmentDAO.findAll()));
            all = issueService.getIssuedItems();
            filter(searchField.getText());
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load issued asset records.");
        }
    }

    private void filter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        issuedTable.setItems(FXCollections.observableArrayList(
                all.stream().filter(i -> s.isEmpty()
                        || i.getItemName().toLowerCase().contains(s)
                        || i.getEmployeeName().toLowerCase().contains(s)
                        || i.getStatus().toLowerCase().contains(s)).toList()
        ));
    }

    @FXML
    public void handleIssueItem() {
        try {
            if (itemCombo.getValue() == null || employeeCombo.getValue() == null || departmentCombo.getValue() == null) {
                AlertUtil.showWarning("Validation", "Please select item, employee, and department.");
                return;
            }
            IssuedItem issue = new IssuedItem();
            issue.setItemId(itemCombo.getValue().getItemId());
            issue.setEmployeeId(employeeCombo.getValue().getEmployeeId());
            issue.setDepartmentId(departmentCombo.getValue().getDepartmentId());
            issue.setQuantity(Integer.parseInt(quantityField.getText().trim()));
            issue.setIssueDate(issueDatePicker.getValue());
            issue.setExpectedReturnDate(expectedReturnPicker.getValue());
            issue.setNotes(notesField.getText());

            issueService.issueItem(issue);
            AlertUtil.showSuccess("Asset issued and inventory updated successfully.");
            quantityField.clear(); notesField.clear();
            load();
        } catch (NumberFormatException ex) {
            AlertUtil.showWarning("Validation", "Quantity must be a positive integer.");
        } catch (Exception ex) {
            AlertUtil.showError("Issue Error", ex.getMessage());
        }
    }
}
