package com.werabe.inventory;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseSettings;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Main entry point for the Werabe University Inventory Management System.
 * Initializes the JavaFX primary stage and loads the modern 3D-inspired login view.
 *
 * <p>Defaults to local Apache Derby Embedded when no explicit DB_TYPE environment
 * variable, system property, or local db.properties file overrides it, enabling
 * one-click local Run inside Apache NetBeans without PowerShell scripts.
 */
public class Main extends Application {

    private static Stage primaryStage;
    private static final AtomicBoolean SHUTDOWN_DONE = new AtomicBoolean(false);

    static {
        configureLocalDesktopDefaults();
    }

    public static void configureLocalDesktopDefaults() {
        boolean explicitType = isNonBlank(System.getenv("DB_TYPE"))
                || isNonBlank(System.getProperty("DB_TYPE"))
                || isNonBlank(System.getProperty("db.type"));
        if (explicitType || hasSavedDbProperties()) {
            return;
        }
        String resolvedDerbyPath = DatabaseSettings.resolveConsistentDerbyPath(DatabaseSettings.DEFAULT_DERBY_DATABASE);
        System.setProperty("db.type", "derby");
        System.setProperty("derby.mode", "embedded");
        if (!isNonBlank(System.getenv("DERBY_DATABASE"))
                && !isNonBlank(System.getProperty("DERBY_DATABASE"))
                && !isNonBlank(System.getProperty("derby.database"))) {
            System.setProperty("derby.database", resolvedDerbyPath);
        }
        if (!isNonBlank(System.getenv("DERBY_AUTO_INIT")) && !isNonBlank(System.getProperty("derby.autoInit"))) {
            System.setProperty("derby.autoInit", "true");
        }
        if (!isNonBlank(System.getenv("WUMS_DEV_MODE")) && !isNonBlank(System.getProperty("wums.dev"))) {
            System.setProperty("wums.dev", "true");
        }
    }

    private static boolean hasSavedDbProperties() {
        Path root = DatabaseSettings.resolveProjectRoot();
        return Files.isRegularFile(root.resolve("src").resolve("main").resolve("resources").resolve("config").resolve("db.properties"))
                || Files.isRegularFile(root.resolve("config").resolve("db.properties"))
                || Files.isRegularFile(Path.of("src", "main", "resources", "config", "db.properties"))
                || Files.isRegularFile(Path.of("config", "db.properties"));
    }

    private static boolean isNonBlank(String value) {
        return value != null && !value.isBlank();
    }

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
