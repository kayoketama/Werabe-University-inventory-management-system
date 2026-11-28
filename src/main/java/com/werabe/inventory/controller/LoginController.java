package com.werabe.inventory.controller;

import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.AnimationUtil;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.Objects;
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

        String rememberedUser = prefs.get("remembered_username", "");
        if (!rememberedUser.isBlank()) {
            usernameField.setText(rememberedUser);
            rememberMeCheck.setSelected(true);
        }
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
            String msg = (ex instanceof IllegalArgumentException || ex instanceof IllegalStateException)
                    ? ex.getMessage()
                    : "Unable to sign in. Verify MySQL connection settings.";
            errorLabel.setText(msg);
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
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
            AlertUtil.showError("Navigation Error", "Could not load the main workspace.");
        }
    }
}
