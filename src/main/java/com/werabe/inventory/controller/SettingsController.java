package com.werabe.inventory.controller;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.model.AuditLog;
import com.werabe.inventory.service.AuditService;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.DateUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class SettingsController {

    @FXML private PasswordField newPasswordField, confirmPasswordField;
    @FXML private Label dbStatusLabel;
    @FXML private TableView<AuditLog> auditTable;
    @FXML private TableColumn<AuditLog, String> colDate, colTime, colUser, colAction, colDesc;

    private final AuditService auditService = new AuditService();
    private final AuthenticationService authService = new AuthenticationService();

    @FXML
    public void initialize() {
        colDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDate(d.getValue().getActionDate())));
        colTime.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatTime(d.getValue().getActionTime())));
        colUser.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));
        colAction.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAction()));
        colDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDescription()));

        boolean connected = DatabaseConnection.testConnection();
        dbStatusLabel.setText("MySQL Connection Status: " + (connected ? "Connected" : "Offline"));

        try {
            auditTable.setItems(FXCollections.observableArrayList(auditService.getLogs(null, null)));
        } catch (Exception ignored) {
        }
    }

    @FXML
    public void handleChangePassword() {
        String p1 = newPasswordField.getText();
        String p2 = confirmPasswordField.getText();
        if (!p1.equals(p2)) {
            AlertUtil.showWarning("Password Mismatch", "New password and confirmation do not match.");
            return;
        }
        try {
            authService.changePassword(SessionManager.getCurrentUser().getUserId(), p1);
            AlertUtil.showSuccess("Password updated successfully.");
            newPasswordField.clear();
            confirmPasswordField.clear();
        } catch (Exception ex) {
            AlertUtil.showError("Password Error", ex.getMessage());
        }
    }
}
