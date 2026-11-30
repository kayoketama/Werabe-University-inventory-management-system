package com.werabe.inventory.api.security;

import java.util.Set;

/**
 * Minimal authenticated actor stored as the Spring Security principal.
 * No password hash or personal data is included.
 */
public record ApiUserPrincipal(
        int userId,
        String username,
        Set<String> roles,
        Set<String> permissions
) {
}
