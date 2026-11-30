package com.werabe.inventory.api.dto.user;

/**
 * API input for the existing AuthenticationService.updateUser operation.
 * Username and password are intentionally not updated by this operation.
 */
public record UserUpdateRequest(
        String fullName,
        String email,
        String phone,
        Integer departmentId,
        String status,
        String roleName
) {
}
