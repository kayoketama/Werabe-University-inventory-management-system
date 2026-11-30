package com.werabe.inventory.api.dto.role;

/**
 * Explicit projection of an existing roles row.
 */
public record RoleResponse(
        int roleId,
        String roleName,
        String description
) {
}
