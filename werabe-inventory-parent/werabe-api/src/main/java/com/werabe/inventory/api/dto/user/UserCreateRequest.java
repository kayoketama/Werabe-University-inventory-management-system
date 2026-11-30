package com.werabe.inventory.api.dto.user;

/**
 * API input for the existing AuthenticationService.createUser operation.
 * The password is raw input only; core hashes it with PasswordUtil/BCrypt.
 */
public record UserCreateRequest(
        String username,
        String password,
        String fullName,
        String email,
        String phone,
        Integer departmentId,
        String status,
        String roleName
) {
}
