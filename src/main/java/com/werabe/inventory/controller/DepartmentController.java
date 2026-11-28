package com.werabe.inventory.controller;

import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.service.AuditService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

public class DepartmentController {

    @FXML private TextField searchField, nameField, codeField, facultyField, headField, contactField, locationField;
    @FXML private TableView<Department> departmentTable;
    @FXML private TableColumn<Department, String> colCode, colName, colFaculty, colHead, colContact, colLocation;

    private final DepartmentDAO departmentDAO = new DepartmentDAO();
    private final AuditService auditService = new AuditService();
    private List<Department> all = List.of();
    private Department selected;

    @FXML
    public void initialize() {
        colCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentCode()));
        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        colFaculty.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFacultyCollege()));
        colHead.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getHeadOfDepartment()));
        colContact.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getContact()));
        colLocation.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLocation()));

        departmentTable.getSelectionModel().selectedItemProperty().addListener((obs, o, d) -> {
            selected = d;
            if (d != null) {
                nameField.setText(d.getDepartmentName());
                codeField.setText(d.getDepartmentCode());
                facultyField.setText(d.getFacultyCollege());
                headField.setText(d.getHeadOfDepartment());
                contactField.setText(d.getContact());
                locationField.setText(d.getLocation());
            }
        });
        searchField.textProperty().addListener((obs, o, q) -> filter(q));
        load();
    }

    private void load() {
        try {
            all = departmentDAO.findAll();
            filter(searchField.getText());
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load university departments.");
        }
    }

    private void filter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        departmentTable.setItems(FXCollections.observableArrayList(
                all.stream().filter(d -> s.isEmpty()
                        || d.getDepartmentName().toLowerCase().contains(s)
                        || d.getDepartmentCode().toLowerCase().contains(s)).toList()
        ));
    }

    @FXML
    public void handleSave() {
        if (ValidationUtil.isBlank(nameField.getText()) || ValidationUtil.isBlank(codeField.getText())
                || ValidationUtil.isBlank(facultyField.getText()) || ValidationUtil.isBlank(headField.getText())) {
            AlertUtil.showWarning("Validation", "Please complete all required fields.");
            return;
        }
        try {
            Department d = selected != null ? selected : new Department();
            d.setDepartmentName(nameField.getText().trim());
            d.setDepartmentCode(codeField.getText().trim().toUpperCase());
            d.setFacultyCollege(facultyField.getText().trim());
            d.setHeadOfDepartment(headField.getText().trim());
            d.setContact(contactField.getText().trim());
            d.setLocation(locationField.getText().trim());
            if (selected == null) {
                departmentDAO.insert(d);
                auditService.log("ADD_DEPARTMENT", "Department", "", "Added department " + d.getDepartmentName());
                AlertUtil.showSuccess("Department added successfully.");
            } else {
                departmentDAO.update(d);
                auditService.log("EDIT_DEPARTMENT", "Department", String.valueOf(d.getDepartmentId()), "Updated department " + d.getDepartmentName());
                AlertUtil.showSuccess("Department updated successfully.");
            }
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Save Error", "Department name and code must be unique.");
        }
    }

    @FXML
    public void handleDelete() {
        if (selected == null) return;
        if (!AlertUtil.showConfirmation("Confirm Delete", "Delete department " + selected.getDepartmentName() + "?")) return;
        try {
            departmentDAO.delete(selected.getDepartmentId());
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Delete Error", "Cannot delete a department with assigned employees or items.");
        }
    }

    @FXML
    public void handleClear() {
        selected = null;
        nameField.clear(); codeField.clear(); facultyField.clear();
        headField.clear(); contactField.clear(); locationField.clear();
        departmentTable.getSelectionModel().clearSelection();
    }
}
