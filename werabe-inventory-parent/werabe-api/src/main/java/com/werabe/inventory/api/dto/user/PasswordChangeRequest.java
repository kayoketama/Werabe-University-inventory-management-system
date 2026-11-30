package com.werabe.inventory.api.dto.user;

/**
 * API input for the existing AuthenticationService.changePassword operation.
 * Only the new raw password is accepted; core performs BCrypt hashing.
 */
public record PasswordChangeRequest(String newPassword) {
}
