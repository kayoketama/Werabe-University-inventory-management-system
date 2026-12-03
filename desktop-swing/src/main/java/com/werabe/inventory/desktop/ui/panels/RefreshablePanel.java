package com.werabe.inventory.desktop.ui.panels;

/**
 * Common contract for all workspace panels that load live data from the Spring Boot REST API.
 */
public interface RefreshablePanel {
    void refreshData();
}
