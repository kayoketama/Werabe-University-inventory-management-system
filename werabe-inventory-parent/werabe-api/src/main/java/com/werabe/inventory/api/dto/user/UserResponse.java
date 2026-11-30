package com.werabe.inventory.api.dto.user;

import java.util.Set;

/**
 * Safe user projection. Password hash, credentials, and security secrets are
 * deliberately excluded.
 */
public record UserResponse(
        int userId,
        String username,
        String fullName,
        String email,
        String phone,
        Integer departmentId,
        String departmentName,
        String status,
        Set<String> roles
) {
}
