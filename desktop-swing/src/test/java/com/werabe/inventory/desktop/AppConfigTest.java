package com.werabe.inventory.desktop;

import com.werabe.inventory.desktop.config.AppConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @AfterEach
    void clearProperties() {
        System.clearProperty("api.base.url");
        System.clearProperty("API_BASE_URL");
    }

    @Test
    void loadsDefaultProductionUrlWhenNoOverrideIsSet() {
        AppConfig config = AppConfig.load();
        assertEquals("https://werabe-api-production.up.railway.app", config.getApiBaseUrl());
        assertTrue(config.getTimeoutSeconds() >= 5);
    }

    @Test
    void respectsSystemPropertyOverrideAndStripsTrailingSlash() {
        System.setProperty("api.base.url", "http://localhost:8080///");
        AppConfig config = AppConfig.load();
        assertEquals("http://localhost:8080", config.getApiBaseUrl());
    }
}
