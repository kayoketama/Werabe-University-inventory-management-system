package com.werabe.inventory;

import com.werabe.inventory.config.DatabaseConnection;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Main entry point for the Werabe University Inventory Management System.
 * Initializes the JavaFX primary stage and loads the modern 3D-inspired login view.
 */
public class Main extends Application {

    private static Stage primaryStage;
    private static final AtomicBoolean SHUTDOWN_DONE = new AtomicBoolean(false);

    @Override
    public void start(Stage stage) throws Exception {
        Runtime.getRuntime().addShutdownHook(new Thread(Main::shutdownResourcesOnce, "wums-derby-shutdown"));
        primaryStage = stage;
        primaryStage.setTitle("WERABE UNIVERSITY — Inventory Management System");
        primaryStage.setMinWidth(1080);
        primaryStage.setMinHeight(700);

        loadAppIcon(primaryStage);

        FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                getClass().getResource("/fxml/login.fxml"),
                "Could not locate /fxml/login.fxml"
        ));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1280, 800);
        scene.getStylesheets().addAll(
                Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm(),
                Objects.requireNonNull(getClass().getResource("/css/login.css")).toExternalForm()
        );

        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    private void loadAppIcon(Stage stage) {
        try (InputStream iconStream = getClass().getResourceAsStream("/images/logo.png")) {
            if (iconStream != null) {
                stage.getIcons().add(new Image(iconStream));
            }
        } catch (Exception ignored) {
            // Optional icon fallback when logo.png is absent
        }
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    @Override
    public void stop() {
        shutdownResourcesOnce();
    }

    private static void shutdownResourcesOnce() {
        if (SHUTDOWN_DONE.compareAndSet(false, true)) {
            DatabaseConnection.closeQuietly();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
