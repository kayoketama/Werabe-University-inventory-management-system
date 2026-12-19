package com.werabe.inventory.controller;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseSettings;
import com.werabe.inventory.config.DatabaseType;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuditService;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.util.AdminPasswordResetTool;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.AnimationUtil;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.prefs.Preferences;

public class LoginController {

    @FXML private VBox loginCard;
    @FXML private ImageView logoImageView;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private CheckBox showPasswordCheck;
    @FXML private CheckBox rememberMeCheck;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private Hyperlink recoverAdminLink;

    private final AuthenticationService authService = new AuthenticationService();
    private final AuditService auditService = new AuditService();
    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);

    @FXML
    public void initialize() {
        AnimationUtil.slideUpFade(loginCard, 24, 380);
        try (InputStream is = getClass().getResourceAsStream("/images/logo.png")) {
            if (is != null) logoImageView.setImage(new Image(is));
        } catch (Exception ignored) {
        }

        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        showPasswordCheck.selectedProperty().addListener((obs, oldVal, show) -> {
            visiblePasswordField.setVisible(show);
            visiblePasswordField.setManaged(show);
            passwordField.setVisible(!show);
            passwordField.setManaged(!show);
        });

        errorLabel.setWrapText(true);
        String rememberedUser = prefs.get("remembered_username", "");
        if (!rememberedUser.isBlank()) {
            usernameField.setText(rememberedUser);
            rememberMeCheck.setSelected(true);
        }

        if (recoverAdminLink != null) {
            boolean localEmbedded = DatabaseConnection.getActiveDatabaseType() == DatabaseType.DERBY_EMBEDDED;
            recoverAdminLink.setVisible(localEmbedded);
            recoverAdminLink.setManaged(localEmbedded);
        }

        checkDatabaseAndInitialAdminAsync();
    }

    private void checkDatabaseAndInitialAdminAsync() {
        Task<Boolean> probe = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return authService.isAdminSetupRequired();
            }
        };
        probe.setOnSucceeded(e -> {
            if (Boolean.TRUE.equals(probe.getValue())) {
                showFirstRunAdminSetupDialog();
            }
        });
        probe.setOnFailed(e -> {
            Throwable ex = probe.getException();
            if (DatabaseConnection.isDevMode()) {
                System.err.println("[WUMS] Startup database check failed: " + DatabaseConnection.formatDiagnosticMessage(ex));
            }
            showErrorBanner(DatabaseConnection.formatDiagnosticMessage(ex));
        });
        Thread t = new Thread(probe, "wru-db-probe");
        t.setDaemon(true);
        t.start();
    }

    private void showFirstRunAdminSetupDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Initial Administrator Setup");
        dialog.setHeaderText("No administrator account was found. Create the first WUMS administrator.");

        ButtonType createBtnType = new ButtonType("Create Administrator", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField userInput = new TextField("admin");
        TextField nameInput = new TextField("System Administrator");
        TextField emailInput = new TextField("admin@wru.edu.et");
        PasswordField passInput = new PasswordField();
        passInput.setPromptText("Minimum 8 characters");
        PasswordField confirmInput = new PasswordField();
        confirmInput.setPromptText("Confirm password");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(userInput, 1, 0);
        grid.add(new Label("Full Name:"), 0, 1);
        grid.add(nameInput, 1, 1);
        grid.add(new Label("Email:"), 0, 2);
        grid.add(emailInput, 1, 2);
        grid.add(new Label("Password:"), 0, 3);
        grid.add(passInput, 1, 3);
        grid.add(new Label("Confirm:"), 0, 4);
        grid.add(confirmInput, 1, 4);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != createBtnType) {
            return;
        }
        if (!passInput.getText().equals(confirmInput.getText())) {
            AlertUtil.showWarning("Password Mismatch", "Administrator password and confirmation do not match.");
            return;
        }
        try {
            boolean created = authService.setupInitialAdmin(
                    userInput.getText(),
                    nameInput.getText(),
                    emailInput.getText(),
                    passInput.getText()
            );
            if (created) {
                usernameField.setText(userInput.getText().trim());
                AlertUtil.showSuccess("Initial administrator account created. You may now sign in.");
            } else {
                AlertUtil.showInfo("Administrator Exists", "An administrator account is already configured.");
            }
        } catch (Exception ex) {
            String message = (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException)
                    ? ex.getMessage()
                    : DatabaseConnection.formatDiagnosticMessage(ex);
            AlertUtil.showError("Setup Error", message);
        }
    }

    private void showErrorBanner(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    @FXML
    public void handleLogin() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        String username = usernameField.getText();
        String password = passwordField.getText();
        loginButton.setDisable(true);

        Task<User> task = new Task<>() {
            @Override
            protected User call() throws Exception {
                return authService.login(username, password);
            }
        };

        task.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            if (rememberMeCheck.isSelected()) {
                prefs.put("remembered_username", username.trim());
            } else {
                prefs.remove("remembered_username");
            }
            openMainDashboard();
        });

        task.setOnFailed(e -> {
            loginButton.setDisable(false);
            Throwable ex = task.getException();
            String msg;
            if (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException) {
                msg = ex.getMessage();
                if ("Invalid username or password.".equals(msg)
                        && DatabaseConnection.getActiveDatabaseType() == DatabaseType.DERBY_EMBEDDED) {
                    msg = msg + " Check Caps Lock, or click 'Recover Local Admin' to safely reset the local administrator password (backup created first).";
                }
            } else {
                msg = DatabaseConnection.formatDiagnosticMessage(ex);
                if (DatabaseConnection.isDevMode() && ex != null) {
                    ex.printStackTrace(System.err);
                }
            }
            showErrorBanner(msg);
        });

        new Thread(task, "wru-login-worker").start();
    }

    @FXML
    public void handleForgotPassword() {
        if (DatabaseConnection.getActiveDatabaseType() == DatabaseType.DERBY_EMBEDDED) {
            handleRecoverLocalAdmin();
            return;
        }
        AlertUtil.showInfo("Password Recovery",
                "Please contact the Werabe University ICT / System Administrator (admin@wru.edu.et) to reset your account credentials.");
    }

    @FXML
    public void handleRecoverLocalAdmin() {
        DatabaseSettings settings = DatabaseConnection.getCurrentSettings();
        if (settings.getType() != DatabaseType.DERBY_EMBEDDED) {
            AlertUtil.showInfo("Local Recovery Unavailable",
                    "In-app administrator recovery is only available for local Apache Derby Embedded databases.");
            return;
        }
        Path dbDir = settings.resolveDerbyDirectory();
        if (dbDir == null || !Files.isDirectory(dbDir)) {
            AlertUtil.showWarning("Database Not Found",
                    "No existing local Derby database directory was found yet. Restart or check the connection status first.");
            return;
        }

        Task<AdminPasswordResetTool.AdminRecord> inspectTask = new Task<>() {
            @Override
            protected AdminPasswordResetTool.AdminRecord call() throws Exception {
                return AdminPasswordResetTool.inspectAdminRecord(settings, AdminPasswordResetTool.DEFAULT_ADMIN_USERNAME);
            }
        };
        inspectTask.setOnSucceeded(e -> showLocalAdminRecoveryDialog(settings, dbDir, inspectTask.getValue()));
        inspectTask.setOnFailed(e -> {
            Throwable ex = inspectTask.getException();
            String msg = (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException)
                    ? ex.getMessage()
                    : DatabaseConnection.formatDiagnosticMessage(ex, settings);
            AlertUtil.showError("Recovery Inspection Failed", msg);
        });
        Thread worker = new Thread(inspectTask, "wums-admin-inspect");
        worker.setDaemon(true);
        worker.start();
    }

    private void showLocalAdminRecoveryDialog(DatabaseSettings settings,
                                              Path dbDir,
                                              AdminPasswordResetTool.AdminRecord record) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Recover Local Administrator Password");
        dialog.setHeaderText("This creates an online backup first, then updates ONLY password_hash for '"
                + record.username() + "'. All users and inventory data remain untouched.");

        ButtonType resetBtnType = new ButtonType("Backup & Reset Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        Label dbInfo = new Label(dbDir.toString());
        dbInfo.setWrapText(true);
        dbInfo.setMaxWidth(380);
        Label accountInfo = new Label("User ID " + record.userId() + " | Role: " + record.roleName()
                + " | Status: " + record.status()
                + " | Items: " + record.itemCount() + " | Users: " + record.totalUsers());

        TextField confirmPhrase = new TextField();
        confirmPhrase.setPromptText("Type RESET-LOCAL-ADMIN");
        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("Minimum 8 characters");
        PasswordField confirmPassField = new PasswordField();
        confirmPassField.setPromptText("Confirm new password");

        grid.add(new Label("Database:"), 0, 0);
        grid.add(dbInfo, 1, 0);
        grid.add(new Label("Account:"), 0, 1);
        grid.add(accountInfo, 1, 1);
        grid.add(new Label("Confirm:"), 0, 2);
        grid.add(confirmPhrase, 1, 2);
        grid.add(new Label("New Password:"), 0, 3);
        grid.add(newPassField, 1, 3);
        grid.add(new Label("Verify Password:"), 0, 4);
        grid.add(confirmPassField, 1, 4);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> choice = dialog.showAndWait();
        if (choice.isEmpty() || choice.get() != resetBtnType) {
            return;
        }
        if (!"RESET-LOCAL-ADMIN".equals(confirmPhrase.getText().trim())) {
            AlertUtil.showWarning("Confirmation Required",
                    "Please type RESET-LOCAL-ADMIN exactly to confirm local administrator password recovery.");
            return;
        }
        String newPass = newPassField.getText();
        String verifyPass = confirmPassField.getText();
        if (newPass == null || newPass.length() < 8) {
            AlertUtil.showWarning("Password Too Short", "New administrator password must be at least 8 characters long.");
            return;
        }
        if (!newPass.equals(verifyPass)) {
            AlertUtil.showWarning("Password Mismatch", "New password and confirmation do not match.");
            return;
        }

        Task<AdminPasswordResetTool.ResetResult> resetTask = new Task<>() {
            @Override
            protected AdminPasswordResetTool.ResetResult call() throws Exception {
                return AdminPasswordResetTool.resetAdminPassword(
                        settings, record.username(), newPass, null, true);
            }
        };
        resetTask.setOnSucceeded(ev -> {
            AdminPasswordResetTool.ResetResult res = resetTask.getValue();
            auditService.log("LOCAL_ADMIN_RECOVERY", "User", String.valueOf(res.userId()),
                    "Recovered local Derby administrator password with pre-change backup.");
            usernameField.setText(res.username());
            passwordField.clear();
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
            String backupMsg = res.backupPath() != null ? "\nBackup saved to:\n" + res.backupPath() : "";
            AlertUtil.showSuccess("Administrator password updated for '" + res.username()
                    + "' (User ID " + res.userId() + ")." + backupMsg);
        });
        resetTask.setOnFailed(ev -> {
            Throwable ex = resetTask.getException();
            String msg = (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException)
                    ? ex.getMessage()
                    : DatabaseConnection.formatDiagnosticMessage(ex, settings);
            AlertUtil.showError("Password Recovery Failed", msg);
        });
        Thread worker = new Thread(resetTask, "wums-admin-reset");
        worker.setDaemon(true);
        worker.start();
    }

    private void openMainDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource("/fxml/main-layout.fxml")));
            Parent root = loader.load();
            Stage stage = (Stage) loginButton.getScene().getWindow();
            javafx.geometry.Rectangle2D bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
            double[] dims = com.werabe.inventory.Main.computeFittedSize(
                    bounds.getWidth(), bounds.getHeight(),
                    com.werabe.inventory.Main.DASHBOARD_PREF_WIDTH,
                    com.werabe.inventory.Main.DASHBOARD_PREF_HEIGHT,
                    com.werabe.inventory.Main.DASHBOARD_MIN_WIDTH,
                    com.werabe.inventory.Main.DASHBOARD_MIN_HEIGHT
            );
            Scene scene = new Scene(root, dims[0], dims[1]);
            scene.getStylesheets().addAll(
                    Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm(),
                    Objects.requireNonNull(getClass().getResource("/css/dashboard.css")).toExternalForm()
            );
            stage.setScene(scene);
            com.werabe.inventory.Main.fitStageToScreen(
                    stage,
                    com.werabe.inventory.Main.DASHBOARD_PREF_WIDTH,
                    com.werabe.inventory.Main.DASHBOARD_PREF_HEIGHT,
                    com.werabe.inventory.Main.DASHBOARD_MIN_WIDTH,
                    com.werabe.inventory.Main.DASHBOARD_MIN_HEIGHT
            );
        } catch (Exception ex) {
            String msg = DatabaseConnection.isDevMode()
                    ? "Could not load the main workspace: " + ex.getMessage()
                    : "Could not load the main workspace.";
            AlertUtil.showError("Navigation Error", msg);
        }
    }
}
