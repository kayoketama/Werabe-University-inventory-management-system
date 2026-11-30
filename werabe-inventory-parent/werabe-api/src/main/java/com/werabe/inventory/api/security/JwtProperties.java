package com.werabe.inventory.api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;

/**
 * JWT settings bound from environment-backed application properties.
 */
@ConfigurationProperties(prefix = "werabe.jwt")
public class JwtProperties {

    private static final int MIN_SECRET_BYTES = 32;

    private final String secret;
    private final long expirationMs;

    public JwtProperties(String secret, long expirationMs) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("WERABE_JWT_SECRET is required");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "WERABE_JWT_SECRET must be at least " + MIN_SECRET_BYTES + " bytes for HS256");
        }
        if (expirationMs <= 0) {
            throw new IllegalArgumentException("WERABE_JWT_EXPIRATION_MS must be positive");
        }
        this.secret = secret;
        this.expirationMs = expirationMs;
    }

    public String getSecret() {
        return secret;
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
