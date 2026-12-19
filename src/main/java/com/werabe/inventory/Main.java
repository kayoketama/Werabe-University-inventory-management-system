package com.werabe.inventory;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseSettings;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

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

    public static final double LOGIN_PREF_WIDTH = 1120;
    public static final double LOGIN_PREF_HEIGHT = 700;
    public static final double LOGIN_MIN_WIDTH = 860;
    public static final double LOGIN_MIN_HEIGHT = 580;

    public static final double DASHBOARD_PREF_WIDTH = 1280;
    public static final double DASHBOARD_PREF_HEIGHT = 740;
    public static final double DASHBOARD_MIN_WIDTH = 940;
    public static final double DASHBOARD_MIN_HEIGHT = 600;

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

    /**
     * Sizes and centers a Stage strictly within the primary screen's visual bounds
     * (excluding the Windows taskbar) so native Minimize, Maximize/Restore, and
     * Close (X) controls are always reachable at any screen resolution.
     */
    public static double[] computeFittedSize(double visualWidth,
                                             double visualHeight,
                                             double prefWidth,
                                             double prefHeight,
                                             double minWidth,
                                             double minHeight) {
        double safeMaxW = Math.max(640, visualWidth - 24);
        double safeMaxH = Math.max(480, visualHeight - 24);
        double clampedMinW = Math.min(minWidth, safeMaxW);
        double clampedMinH = Math.min(minHeight, safeMaxH);
        double targetW = Math.max(clampedMinW, Math.min(prefWidth, safeMaxW));
        double targetH = Math.max(clampedMinH, Math.min(prefHeight, safeMaxH));
        return new double[]{targetW, targetH, clampedMinW, clampedMinH};
    }

    public static void fitStageToScreen(Stage stage,
                                        double prefWidth,
                                        double prefHeight,
                                        double minWidth,
                                        double minHeight) {
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double[] dims = computeFittedSize(
                bounds.getWidth(), bounds.getHeight(),
                prefWidth, prefHeight, minWidth, minHeight
        );
        double targetW = dims[0];
        double targetH = dims[1];
        double clampedMinW = dims[2];
        double clampedMinH = dims[3];

        if (stage.isFullScreen()) {
            stage.setFullScreen(false);
        }
        stage.setResizable(true);
        stage.setMinWidth(clampedMinW);
        stage.setMinHeight(clampedMinH);
        stage.setWidth(targetW);
        stage.setHeight(targetH);
        stage.setX(bounds.getMinX() + Math.max(0, (bounds.getWidth() - targetW) / 2.0));
        stage.setY(bounds.getMinY() + Math.max(0, (bounds.getHeight() - targetH) / 2.0));
    }

    @Override
    public void start(Stage stage) throws Exception {
        Runtime.getRuntime().addShutdownHook(new Thread(Main::shutdownResourcesOnce, "wums-derby-shutdown"));
        primaryStage = stage;
        stage.initStyle(StageStyle.DECORATED);
        stage.setResizable(true);
        stage.setFullScreen(false);
        primaryStage.setTitle("WERABE UNIVERSITY — Inventory Management System");

        loadAppIcon(primaryStage);

        FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                getClass().getResource("/fxml/login.fxml"),
                "Could not locate /fxml/login.fxml"
        ));
        Parent root = loader.load();

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double[] dims = computeFittedSize(
                bounds.getWidth(), bounds.getHeight(),
                LOGIN_PREF_WIDTH, LOGIN_PREF_HEIGHT, LOGIN_MIN_WIDTH, LOGIN_MIN_HEIGHT
        );
        Scene scene = new Scene(root, dims[0], dims[1]);
        scene.getStylesheets().addAll(
                Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm(),
                Objects.requireNonNull(getClass().getResource("/css/login.css")).toExternalForm()
        );

        primaryStage.setScene(scene);
        fitStageToScreen(primaryStage, LOGIN_PREF_WIDTH, LOGIN_PREF_HEIGHT, LOGIN_MIN_WIDTH, LOGIN_MIN_HEIGHT);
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
