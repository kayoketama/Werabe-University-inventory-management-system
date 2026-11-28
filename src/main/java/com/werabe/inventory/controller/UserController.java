package com.werabe.inventory.controller;

import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.util.AlertUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class UserController {

    @FXML private TextField usernameField, fullNameField, emailField, phoneField;
    @FXML private ComboBox<String> roleCombo, statusCombo;
    @FXML private ComboBox<Department> departmentCombo;
    @FXML private PasswordField passwordField;
    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, String> colUsername, colFullName, colEmail, colRole, colDepartment, colStatus;

    private final AuthenticationService authService = new AuthenticationService();
    private final DepartmentDAO departmentDAO = new DepartmentDAO();
    private User selected;

    @FXML
    public void initialize() {
        colUsername.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));
        colFullName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));
        colEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        colRole.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRoleName()));
        colDepartment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        roleCombo.setItems(FXCollections.observableArrayList("ADMIN", "INVENTORY_MANAGER", "DEPARTMENT_MANAGER", "STAFF"));
        statusCombo.setItems(FXCollections.observableArrayList("Active", "Inactive", "Locked"));
        roleCombo.setValue("STAFF");
        statusCombo.setValue("Active");

        userTable.getSelectionModel().selectedItemProperty().addListener((obs, o, u) -> {
            selected = u;
            if (u != null) {
                usernameField.setText(u.getUsername());
                usernameField.setDisable(true);
                fullNameField.setText(u.getFullName());
                emailField.setText(u.getEmail());
                phoneField.setText(u.getPhone());
                roleCombo.setValue(u.getRoleName());
                statusCombo.setValue(u.getStatus());
                if (u.getDepartmentId() != null) {
                    departmentCombo.getItems().stream()
                            .filter(d -> d.getDepartmentId() == u.getDepartmentId())
                            .findFirst().ifPresent(departmentCombo::setValue);
                }
            }
        });
        load();
    }

    private void load() {
        try {
            departmentCombo.setItems(FXCollections.observableArrayList(departmentDAO.findAll()));
            userTable.setItems(FXCollections.observableArrayList(authService.getAllUsers()));
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load user accounts.");
        }
    }

    @FXML
    public void handleSave() {
        try {
            if (selected == null) {
                User u = new User();
                u.setUsername(usernameField.getText());
                u.setFullName(fullNameField.getText());
                u.setEmail(emailField.getText());
                u.setPhone(phoneField.getText());
                u.setDepartmentId(departmentCombo.getValue() != null ? departmentCombo.getValue().getDepartmentId() : null);
                u.setStatus(statusCombo.getValue());
                authService.createUser(u, passwordField.getText(), roleCombo.getValue());
                AlertUtil.showSuccess("User account created successfully.");
            } else {
                selected.setFullName(fullNameField.getText());
                selected.setEmail(emailField.getText());
                selected.setPhone(phoneField.getText());
                selected.setDepartmentId(departmentCombo.getValue() != null ? departmentCombo.getValue().getDepartmentId() : null);
                selected.setStatus(statusCombo.getValue());
                authService.updateUser(selected, roleCombo.getValue());
                if (!passwordField.getText().isBlank()) {
                    authService.changePassword(selected.getUserId(), passwordField.getText());
                }
                AlertUtil.showSuccess("User account updated successfully.");
            }
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("User Management Error", ex.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        selected = null;
        usernameField.setDisable(false);
        usernameField.clear(); fullNameField.clear(); emailField.clear();
        phoneField.clear(); passwordField.clear();
        userTable.getSelectionModel().clearSelection();
    }
}
