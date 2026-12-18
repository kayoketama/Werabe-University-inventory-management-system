package com.werabe.inventory.controller;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuthenticationService;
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
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.InputStream;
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

    private final AuthenticationService authService = new AuthenticationService();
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
        AlertUtil.showInfo("Password Recovery",
                "Please contact the Werabe University ICT / System Administrator (admin@wru.edu.et) to reset your account credentials.");
    }

    private void openMainDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource("/fxml/main-layout.fxml")));
            Parent root = loader.load();
            Stage stage = (Stage) loginButton.getScene().getWindow();
            Scene scene = new Scene(root, 1360, 840);
            scene.getStylesheets().addAll(
                    Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm(),
                    Objects.requireNonNull(getClass().getResource("/css/dashboard.css")).toExternalForm()
            );
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception ex) {
            String msg = DatabaseConnection.isDevMode()
                    ? "Could not load the main workspace: " + ex.getMessage()
                    : "Could not load the main workspace.";
            AlertUtil.showError("Navigation Error", msg);
        }
    }
}
