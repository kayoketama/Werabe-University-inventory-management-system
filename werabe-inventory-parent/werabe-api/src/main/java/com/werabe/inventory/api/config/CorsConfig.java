package com.werabe.inventory.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

/**
 * Explicit CORS policy for the React client.
 *
 * <p>Origins come from {@code WERABE_CORS_ALLOWED_ORIGINS} via
 * {@code werabe.cors.allowed-origins}. The local default is the Vite dev
 * server only. Wildcard origins are rejected so CORS can never become an
 * authorization mechanism for authenticated API access.</p>
 */
@Configuration
public class CorsConfig {

    private final String allowedOrigins;

    public CorsConfig(
            @Value("${werabe.cors.allowed-origins:http://localhost:3000}") String allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(parseOrigins(allowedOrigins));
        configuration.setAllowedMethods(List.of(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()));
        configuration.setAllowedHeaders(List.of(
                HttpHeaders.AUTHORIZATION,
                HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT));
        configuration.setExposedHeaders(List.of());
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    private static List<String> parseOrigins(String configured) {
        if (configured == null || configured.isBlank()) {
            throw new IllegalArgumentException("WERABE_CORS_ALLOWED_ORIGINS must contain at least one origin");
        }

        List<String> origins = Arrays.stream(configured.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(CorsConfig::normalizeOrigin)
                .distinct()
                .toList();

        if (origins.isEmpty()) {
            throw new IllegalArgumentException("WERABE_CORS_ALLOWED_ORIGINS must contain at least one origin");
        }
        return origins;
    }

    private static String normalizeOrigin(String rawOrigin) {
        String value = rawOrigin.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.isEmpty() || value.contains("*")) {
            throw new IllegalArgumentException(
                    "WERABE_CORS_ALLOWED_ORIGINS does not allow wildcard origins: " + rawOrigin);
        }

        try {
            URI uri = URI.create(value);
            boolean validScheme = "http".equals(uri.getScheme()) || "https".equals(uri.getScheme());
            boolean hasPath = uri.getPath() != null && !uri.getPath().isEmpty();
            if (!validScheme || uri.getHost() == null || uri.getPort() == -2
                    || uri.getUserInfo() != null || hasPath
                    || uri.getQuery() != null || uri.getFragment() != null) {
                throw new IllegalArgumentException("Invalid origin: " + rawOrigin);
            }
            return uri.getScheme() + "://" + uri.getAuthority();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "WERABE_CORS_ALLOWED_ORIGINS contains an invalid origin: " + rawOrigin, exception);
        }
    }
}
