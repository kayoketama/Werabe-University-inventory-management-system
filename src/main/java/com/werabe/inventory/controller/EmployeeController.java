package com.werabe.inventory.controller;

import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.dao.EmployeeDAO;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.model.Employee;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

public class EmployeeController {

    @FXML private TextField searchField, fullNameField, phoneField, emailField, positionField;
    @FXML private ComboBox<String> genderCombo, typeCombo, statusCombo;
    @FXML private ComboBox<Department> departmentCombo;
    @FXML private TableView<Employee> employeeTable;
    @FXML private TableColumn<Employee, String> colName, colGender, colPhone, colEmail, colPosition, colDepartment, colType, colStatus;

    private final EmployeeDAO employeeDAO = new EmployeeDAO();
    private final DepartmentDAO departmentDAO = new DepartmentDAO();
    private List<Employee> all = List.of();
    private Employee selected;

    @FXML
    public void initialize() {
        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));
        colGender.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGender()));
        colPhone.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPhone()));
        colEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        colPosition.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPosition()));
        colDepartment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmployeeType()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        genderCombo.setItems(FXCollections.observableArrayList("Male", "Female", "Other"));
        typeCombo.setItems(FXCollections.observableArrayList("Academic", "Administrative", "Technical", "Support"));
        statusCombo.setItems(FXCollections.observableArrayList("Active", "On Leave", "Inactive"));
        genderCombo.getSelectionModel().selectFirst();
        typeCombo.getSelectionModel().selectFirst();
        statusCombo.getSelectionModel().selectFirst();

        employeeTable.getSelectionModel().selectedItemProperty().addListener((obs, o, emp) -> {
            selected = emp;
            if (emp != null) {
                fullNameField.setText(emp.getFullName());
                genderCombo.setValue(emp.getGender());
                phoneField.setText(emp.getPhone());
                emailField.setText(emp.getEmail());
                positionField.setText(emp.getPosition());
                typeCombo.setValue(emp.getEmployeeType());
                statusCombo.setValue(emp.getStatus());
                departmentCombo.getItems().stream()
                        .filter(d -> d.getDepartmentId() == emp.getDepartmentId())
                        .findFirst().ifPresent(departmentCombo::setValue);
            }
        });
        searchField.textProperty().addListener((obs, o, q) -> filter(q));
        load();
    }

    private void load() {
        try {
            departmentCombo.setItems(FXCollections.observableArrayList(departmentDAO.findAll()));
            all = employeeDAO.findAll();
            filter(searchField.getText());
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load employees.");
        }
    }

    private void filter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        employeeTable.setItems(FXCollections.observableArrayList(
                all.stream().filter(e -> s.isEmpty()
                        || e.getFullName().toLowerCase().contains(s)
                        || e.getEmail().toLowerCase().contains(s)
                        || e.getPosition().toLowerCase().contains(s)).toList()
        ));
    }

    @FXML
    public void handleSave() {
        if (ValidationUtil.isBlank(fullNameField.getText()) || !ValidationUtil.isValidEmail(emailField.getText())
                || !ValidationUtil.isValidPhone(phoneField.getText()) || departmentCombo.getValue() == null) {
            AlertUtil.showWarning("Validation", "Please complete all required fields with a valid email and phone number.");
            return;
        }
        try {
            Employee emp = selected != null ? selected : new Employee();
            emp.setFullName(fullNameField.getText().trim());
            emp.setGender(genderCombo.getValue());
            emp.setPhone(phoneField.getText().trim());
            emp.setEmail(emailField.getText().trim());
            emp.setPosition(positionField.getText().trim());
            emp.setDepartmentId(departmentCombo.getValue().getDepartmentId());
            emp.setEmployeeType(typeCombo.getValue());
            emp.setStatus(statusCombo.getValue());

            if (selected == null) {
                employeeDAO.insert(emp);
                AlertUtil.showSuccess("Employee added successfully.");
            } else {
                employeeDAO.update(emp);
                AlertUtil.showSuccess("Employee updated successfully.");
            }
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Save Error", "Employee email must be unique.");
        }
    }

    @FXML
    public void handleDelete() {
        if (selected == null) return;
        if (!AlertUtil.showConfirmation("Delete Employee", "Remove employee " + selected.getFullName() + "?")) return;
        try {
            employeeDAO.delete(selected.getEmployeeId());
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Delete Error", "Cannot delete employee with active issued item records.");
        }
    }

    @FXML
    public void handleClear() {
        selected = null;
        fullNameField.clear(); phoneField.clear(); emailField.clear(); positionField.clear();
        employeeTable.getSelectionModel().clearSelection();
    }
}
