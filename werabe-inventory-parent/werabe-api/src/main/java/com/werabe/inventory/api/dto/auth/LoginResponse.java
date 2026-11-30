package com.werabe.inventory.api.dto.auth;

import java.util.Set;

/**
 * Safe login response. It intentionally contains no password hash or PII.
 */
public record LoginResponse(
        String token,
        int userId,
        String username,
        Set<String> roles,
        Set<String> permissions
) {
}
