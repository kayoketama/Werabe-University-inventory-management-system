package com.werabe.inventory.api.dto.permission;

/**
 * Explicit projection of an existing permissions row. No authorization
 * semantics are invented; this only exposes the stored code and description.
 */
public record PermissionResponse(
        int permissionId,
        String permissionCode,
        String description
) {
}
