package com.werabe.inventory.controller;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseSettings;
import com.werabe.inventory.config.DatabaseType;
import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.model.AuditLog;
import com.werabe.inventory.service.AuditService;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.DateUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.io.IOException;

public class SettingsController {

    @FXML private PasswordField newPasswordField, confirmPasswordField;
    @FXML private Label dbTypeLabel, dbNameLabel, dbStatusLabel;
    @FXML private ComboBox<DatabaseType> dbEngineCombo;
    @FXML private TextField dbNameField, dbHostField, dbPortField, dbUserField;
    @FXML private PasswordField dbPasswordField;
    @FXML private Button testDbBtn, applyDbBtn;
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

        initializeDatabaseControls();
        refreshAuditLogs();
    }

    private void initializeDatabaseControls() {
        DatabaseSettings current = DatabaseConnection.getCurrentSettings();
        dbEngineCombo.setItems(FXCollections.observableArrayList(
                DatabaseType.MYSQL,
                DatabaseType.DERBY_EMBEDDED,
                DatabaseType.DERBY_NETWORK
        ));
        dbEngineCombo.setValue(current.getType());
        dbNameField.setText(current.getType().isDerby() ? current.getDerbyDatabase() : current.getDisplayDatabaseName());
        dbHostField.setText(current.getDerbyHost());
        dbPortField.setText(String.valueOf(current.getType() == DatabaseType.MYSQL ? 3306 : current.getDerbyPort()));
        dbUserField.setText(current.getUsername());
        dbPasswordField.clear();

        dbEngineCombo.valueProperty().addListener((obs, oldType, newType) -> updateFieldStates(newType));
        updateFieldStates(current.getType());

        boolean isAdmin = SessionManager.getCurrentUser() != null
                && "ADMIN".equalsIgnoreCase(SessionManager.getCurrentUser().getRoleName());
        dbEngineCombo.setDisable(!isAdmin);
        dbNameField.setDisable(!isAdmin);
        dbHostField.setDisable(!isAdmin || current.getType() == DatabaseType.DERBY_EMBEDDED);
        dbPortField.setDisable(!isAdmin || current.getType() == DatabaseType.DERBY_EMBEDDED);
        dbUserField.setDisable(!isAdmin);
        dbPasswordField.setDisable(!isAdmin);
        applyDbBtn.setDisable(!isAdmin);

        updateStatusLabels(current, null);
        runConnectionTestAsync(current, false);
    }

    private void updateFieldStates(DatabaseType type) {
        boolean isAdmin = SessionManager.getCurrentUser() != null
                && "ADMIN".equalsIgnoreCase(SessionManager.getCurrentUser().getRoleName());
        boolean networkFieldsNeeded = type != DatabaseType.DERBY_EMBEDDED;
        dbHostField.setDisable(!isAdmin || !networkFieldsNeeded);
        dbPortField.setDisable(!isAdmin || !networkFieldsNeeded);
        if (type == DatabaseType.MYSQL && ("1527".equals(dbPortField.getText().trim()) || dbPortField.getText().isBlank())) {
            dbPortField.setText("3306");
        } else if (type == DatabaseType.DERBY_NETWORK && ("3306".equals(dbPortField.getText().trim()) || dbPortField.getText().isBlank())) {
            dbPortField.setText("1527");
        }
    }

    private DatabaseSettings buildSettingsFromForm() {
        DatabaseType selected = dbEngineCombo.getValue() != null ? dbEngineCombo.getValue() : DatabaseType.MYSQL;
        String dbName = dbNameField.getText() == null ? "" : dbNameField.getText().trim();
        String host = dbHostField.getText() == null ? "localhost" : dbHostField.getText().trim();
        String portRaw = dbPortField.getText() == null ? "" : dbPortField.getText().trim();
        String user = dbUserField.getText() == null ? "" : dbUserField.getText().trim();
        String password = dbPasswordField.getText() == null ? "" : dbPasswordField.getText();

        if (selected == DatabaseType.DERBY_EMBEDDED) {
            return DatabaseSettings.forDerbyEmbedded(
                    dbName.isEmpty() ? DatabaseSettings.DEFAULT_DERBY_DATABASE : dbName,
                    user,
                    password,
                    true
            );
        }

        int port;
        try {
            port = portRaw.isEmpty()
                    ? (selected == DatabaseType.MYSQL ? 3306 : DatabaseSettings.DEFAULT_DERBY_PORT)
                    : Integer.parseInt(portRaw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Port must be a valid number between 1 and 65535.");
        }

        if (selected == DatabaseType.DERBY_NETWORK) {
            return DatabaseSettings.forDerbyNetwork(
                    host.isEmpty() ? DatabaseSettings.DEFAULT_DERBY_HOST : host,
                    port,
                    dbName.isEmpty() ? DatabaseSettings.DEFAULT_DERBY_DATABASE : dbName,
                    user,
                    password,
                    true
            );
        }

        String safeDbName = dbName.isEmpty() ? "werabe_inventory" : dbName;
        String safeHost = host.isEmpty() ? "localhost" : host;
        String mysqlUrl = "jdbc:mysql://" + safeHost + ":" + port + "/" + safeDbName
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        return DatabaseSettings.forMySql(mysqlUrl, user, password);
    }

    private void updateStatusLabels(DatabaseSettings settings, DatabaseConnection.ConnectionTestResult result) {
        dbTypeLabel.setText("Database Type: " + settings.getType().getDisplayName());
        dbNameLabel.setText("Database Name: " + settings.getDisplayDatabaseName());
        if (result == null) {
            dbStatusLabel.setText("Connection Status: Checking...");
        } else {
            dbStatusLabel.setText("Connection Status: " + (result.connected() ? "Connected" : "Offline")
                    + " (" + result.latencyMs() + " ms)");
        }
    }

    private void runConnectionTestAsync(DatabaseSettings settings, boolean showAlert) {
        testDbBtn.setDisable(true);
        dbStatusLabel.setText("Connection Status: Testing...");

        Task<DatabaseConnection.ConnectionTestResult> task = new Task<>() {
            @Override
            protected DatabaseConnection.ConnectionTestResult call() {
                return DatabaseConnection.testConnectionDetailed(settings);
            }
        };

        task.setOnSucceeded(e -> {
            testDbBtn.setDisable(false);
            DatabaseConnection.ConnectionTestResult result = task.getValue();
            updateStatusLabels(settings, result);
            if (showAlert) {
                if (result.connected()) {
                    AlertUtil.showSuccess(result.message());
                } else {
                    AlertUtil.showError("Database Connection Failed", result.message());
                }
            }
        });

        task.setOnFailed(e -> {
            testDbBtn.setDisable(false);
            dbStatusLabel.setText("Connection Status: Offline");
            if (showAlert) {
                AlertUtil.showError("Database Connection Error",
                        DatabaseConnection.formatDiagnosticMessage(task.getException(), settings));
            }
        });

        Thread worker = new Thread(task, "wums-db-test");
        worker.setDaemon(true);
        worker.start();
    }

    private void refreshAuditLogs() {
        try {
            auditTable.setItems(FXCollections.observableArrayList(auditService.getLogs(null, null)));
        } catch (Exception ignored) {
        }
    }

    @FXML
    public void handleTestDatabaseConnection() {
        try {
            DatabaseSettings candidate = buildSettingsFromForm();
            runConnectionTestAsync(candidate, true);
        } catch (IllegalArgumentException ex) {
            AlertUtil.showWarning("Invalid Database Settings", ex.getMessage());
        }
    }

    @FXML
    public void handleSaveDatabaseSettings() {
        if (SessionManager.getCurrentUser() == null
                || !"ADMIN".equalsIgnoreCase(SessionManager.getCurrentUser().getRoleName())) {
            AlertUtil.showWarning("Access Restricted", "Only administrators can change database settings.");
            return;
        }
        try {
            DatabaseSettings candidate = buildSettingsFromForm();
            DatabaseConnection.ConnectionTestResult test = DatabaseConnection.testConnectionDetailed(candidate);
            if (!test.connected()) {
                AlertUtil.showError("Cannot Switch Database", test.message());
                updateStatusLabels(candidate, test);
                return;
            }
            DatabaseConnection.saveSettingsToFile(candidate);
            DatabaseConnection.configure(candidate);
            updateStatusLabels(candidate, test);
            refreshAuditLogs();
            AlertUtil.showSuccess("Switched to " + candidate.getType().getDisplayName()
                    + " (" + candidate.getDisplayDatabaseName() + ").");
        } catch (IllegalArgumentException ex) {
            AlertUtil.showWarning("Invalid Database Settings", ex.getMessage());
        } catch (IOException ex) {
            AlertUtil.showError("Save Failed", "Could not save local db.properties file.");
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
