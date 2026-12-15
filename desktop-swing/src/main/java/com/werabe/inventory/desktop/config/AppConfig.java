package com.werabe.inventory.desktop.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.prefs.Preferences;

/**
 * Centralized configuration loader for the Werabe University Swing desktop client.
 *
 * Resolution priority for API_BASE_URL:
 * 1. JVM System property (-Dapi.base.url=... or -DAPI_BASE_URL=...)
 * 2. OS Environment variable (API_BASE_URL or WERABE_API_BASE_URL)
 * 3. Local .env file (.env or desktop-swing/.env)
 * 4. Saved desktop user preference (when using loadForDesktop())
 * 5. Classpath resource /config/app.properties (default production URL)
 */
public final class AppConfig {

    public static final String DEFAULT_API_BASE_URL = "https://werabe-api-production.up.railway.app";
    public static final String LOCAL_API_BASE_URL = "http://localhost:18080";
    public static final String ALT_LOCAL_API_BASE_URL = "http://localhost:8080";
    private static final int DEFAULT_TIMEOUT_SECONDS = 20;
    private static final String PREF_API_BASE_URL = "apiBaseUrl";

    private final String apiBaseUrl;
    private final int timeoutSeconds;
    private final String appName;

    private AppConfig(String apiBaseUrl, int timeoutSeconds, String appName) {
        this.apiBaseUrl = normalizeBaseUrl(apiBaseUrl);
        this.timeoutSeconds = Math.max(5, timeoutSeconds);
        this.appName = appName;
    }

    public static AppConfig load() {
        return loadInternal(false);
    }

    public static AppConfig loadForDesktop() {
        return loadInternal(true);
    }

    private static AppConfig loadInternal(boolean useSavedPreference) {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/config/app.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // Fall back to defaults below
        }

        Map<String, String> dotEnv = loadDotEnv();

        String explicitOverride = firstNonBlank(
                System.getProperty("api.base.url"),
                System.getProperty("API_BASE_URL"),
                System.getenv("API_BASE_URL"),
                System.getenv("WERABE_API_BASE_URL"),
                dotEnv.get("API_BASE_URL")
        );

        String savedPreference = useSavedPreference && explicitOverride == null
                ? getSavedPreferredBaseUrl()
                : null;

        String baseUrl = firstNonBlank(
                explicitOverride,
                savedPreference,
                props.getProperty("api.base.url"),
                DEFAULT_API_BASE_URL
        );

        String timeoutRaw = firstNonBlank(
                System.getProperty("api.timeout.seconds"),
                System.getenv("API_TIMEOUT_SECONDS"),
                dotEnv.get("API_TIMEOUT_SECONDS"),
                props.getProperty("api.timeout.seconds")
        );

        int timeout = DEFAULT_TIMEOUT_SECONDS;
        if (timeoutRaw != null) {
            try {
                timeout = Integer.parseInt(timeoutRaw.trim());
            } catch (NumberFormatException ignored) {
                timeout = DEFAULT_TIMEOUT_SECONDS;
            }
        }

        String appName = firstNonBlank(
                props.getProperty("app.name"),
                "WERABE UNIVERSITY — Inventory Management System"
        );

        return new AppConfig(baseUrl, timeout, appName);
    }

    public static AppConfig forBaseUrl(String baseUrl) {
        return new AppConfig(baseUrl, DEFAULT_TIMEOUT_SECONDS, "WERABE UNIVERSITY — Inventory Management System");
    }

    public static String getSavedPreferredBaseUrl() {
        try {
            String val = Preferences.userNodeForPackage(AppConfig.class).get(PREF_API_BASE_URL, null);
            return (val == null || val.isBlank()) ? null : normalizeBaseUrl(val);
        } catch (SecurityException ignored) {
            return null;
        }
    }

    public static void savePreferredBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return;
        }
        try {
            Preferences.userNodeForPackage(AppConfig.class).put(PREF_API_BASE_URL, normalizeBaseUrl(baseUrl));
        } catch (SecurityException ignored) {
            // Ignore restricted OS preferences environments
        }
    }

    public String getApiBaseUrl() {
        return apiBaseUrl;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public String getAppName() {
        return appName;
    }

    public static String normalizeBaseUrl(String url) {
        String trimmed = url == null ? DEFAULT_API_BASE_URL : url.trim();
        if (trimmed.isEmpty()) {
            trimmed = DEFAULT_API_BASE_URL;
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static Map<String, String> loadDotEnv() {
        Map<String, String> map = new HashMap<>();
        Path[] candidates = {Path.of(".env"), Path.of("desktop-swing", ".env")};
        for (Path path : candidates) {
            if (Files.isRegularFile(path)) {
                try {
                    for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                        String trimmed = line.trim();
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                            continue;
                        }
                        int idx = trimmed.indexOf('=');
                        if (idx > 0) {
                            String key = trimmed.substring(0, idx).trim();
                            String val = trimmed.substring(idx + 1).trim();
                            if ((val.startsWith("\"") && val.endsWith("\""))
                                    || (val.startsWith("'") && val.endsWith("'"))) {
                                val = val.substring(1, val.length() - 1);
                            }
                            map.putIfAbsent(key, val);
                        }
                    }
                } catch (IOException ignored) {
                    // Ignore unreadable optional .env
                }
                break;
            }
        }
        return map;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
