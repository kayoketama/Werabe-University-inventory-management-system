package com.werabe.inventory.controller;

import com.werabe.inventory.dao.EmployeeDAO;
import com.werabe.inventory.model.Employee;
import com.werabe.inventory.model.IssuedItem;
import com.werabe.inventory.model.ReturnedItem;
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

public class ReturnController {

    @FXML private ComboBox<IssuedItem> activeIssueCombo;
    @FXML private ComboBox<Employee> returnedByCombo;
    @FXML private ComboBox<String> condBeforeCombo, condAfterCombo;
    @FXML private DatePicker returnDatePicker;
    @FXML private TextField remarksField;
    @FXML private TableView<ReturnedItem> returnedTable;
    @FXML private TableColumn<ReturnedItem, Number> colId, colIssueId;
    @FXML private TableColumn<ReturnedItem, String> colItem, colEmployee, colDate, colBefore, colAfter, colRemarks;

    private final IssueService issueService = new IssueService();
    private final EmployeeDAO employeeDAO = new EmployeeDAO();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getReturnId()));
        colIssueId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getIssueId()));
        colItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colEmployee.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReturnedByName()));
        colDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDate(d.getValue().getReturnDate())));
        colBefore.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getConditionBeforeReturn()));
        colAfter.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getConditionAfterReturn()));
        colRemarks.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRemarks()));

        condBeforeCombo.setItems(FXCollections.observableArrayList("New", "Good", "Fair", "Damaged"));
        condAfterCombo.setItems(FXCollections.observableArrayList("New", "Good", "Fair", "Damaged", "Lost"));
        condBeforeCombo.setValue("Good");
        condAfterCombo.setValue("Good");
        returnDatePicker.setValue(LocalDate.now());
        load();
    }

    private void load() {
        try {
            List<IssuedItem> active = issueService.getIssuedItems().stream()
                    .filter(i -> !"Returned".equalsIgnoreCase(i.getStatus())).toList();
            activeIssueCombo.setItems(FXCollections.observableArrayList(active));
            returnedByCombo.setItems(FXCollections.observableArrayList(employeeDAO.findAll()));
            returnedTable.setItems(FXCollections.observableArrayList(issueService.getReturnedItems()));
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load returned items.");
        }
    }

    @FXML
    public void handleRecordReturn() {
        try {
            if (activeIssueCombo.getValue() == null || returnedByCombo.getValue() == null) {
                AlertUtil.showWarning("Validation", "Select the active issued record and returning employee.");
                return;
            }
            ReturnedItem ret = new ReturnedItem();
            ret.setIssueId(activeIssueCombo.getValue().getIssueId());
            ret.setReturnedBy(returnedByCombo.getValue().getEmployeeId());
            ret.setReturnDate(returnDatePicker.getValue());
            ret.setConditionBeforeReturn(condBeforeCombo.getValue());
            ret.setConditionAfterReturn(condAfterCombo.getValue());
            ret.setRemarks(remarksField.getText());

            issueService.returnItem(ret);
            AlertUtil.showSuccess("Returned item recorded and inventory stock restored.");
            remarksField.clear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Return Error", ex.getMessage());
        }
    }
}
