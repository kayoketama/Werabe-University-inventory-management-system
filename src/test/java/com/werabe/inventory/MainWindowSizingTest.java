package com.werabe.inventory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that window sizing calculations keep the WUMS JavaFX Stage strictly
 * inside visible desktop bounds across 1024x768, 1280x800, 1366x768, and 1920x1080
 * so OS Minimize, Maximize/Restore, and Close (X) controls remain accessible.
 */
class MainWindowSizingTest {

    @Test
    void testDashboardFitsAllTargetResolutions() {
        double[][] visualBounds = {
                {1024, 728}, // 1024x768 with Windows taskbar
                {1280, 760}, // 1280x800 with Windows taskbar
                {1366, 728}, // 1366x768 with Windows taskbar
                {1920, 1040} // 1920x1080 with Windows taskbar
        };

        for (double[] screen : visualBounds) {
            double vw = screen[0];
            double vh = screen[1];

            double[] dash = Main.computeFittedSize(
                    vw, vh,
                    Main.DASHBOARD_PREF_WIDTH, Main.DASHBOARD_PREF_HEIGHT,
                    Main.DASHBOARD_MIN_WIDTH, Main.DASHBOARD_MIN_HEIGHT
            );
            assertTrue(dash[0] <= vw, "Dashboard width " + dash[0] + " exceeds visual width " + vw);
            assertTrue(dash[1] <= vh, "Dashboard height " + dash[1] + " exceeds visual height " + vh);
            assertTrue(dash[2] <= dash[0], "Min width exceeds fitted width");
            assertTrue(dash[3] <= dash[1], "Min height exceeds fitted height");

            double[] login = Main.computeFittedSize(
                    vw, vh,
                    Main.LOGIN_PREF_WIDTH, Main.LOGIN_PREF_HEIGHT,
                    Main.LOGIN_MIN_WIDTH, Main.LOGIN_MIN_HEIGHT
            );
            assertTrue(login[0] <= vw, "Login width " + login[0] + " exceeds visual width " + vw);
            assertTrue(login[1] <= vh, "Login height " + login[1] + " exceeds visual height " + vh);
        }
    }
}
