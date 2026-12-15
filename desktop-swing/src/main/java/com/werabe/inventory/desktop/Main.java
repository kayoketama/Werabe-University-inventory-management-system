package com.werabe.inventory.desktop;

import com.werabe.inventory.desktop.config.AppConfig;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.ui.LoginFrame;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.SwingUtilities;

/**
 * Entry point for the Werabe University Inventory Management System
 * Java Swing Desktop Frontend.
 *
 * Communicates exclusively over HTTP/REST with the existing Spring Boot API
 * (no direct database/JDBC connection).
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        UiTheme.installLookAndFeel();
        AppConfig config = AppConfig.loadForDesktop();
        ServiceRegistry services = new ServiceRegistry(config);

        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(services);
            loginFrame.setVisible(true);
        });
    }
}
