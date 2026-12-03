package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.auth.SessionContext;
import com.werabe.inventory.desktop.auth.UserRole;
import com.werabe.inventory.desktop.model.AuthModels.LoginRequest;
import com.werabe.inventory.desktop.model.AuthModels.LoginResponse;
import com.werabe.inventory.desktop.model.UserDto;

import java.util.Set;

/**
 * Authenticates against the existing Spring Boot /api/auth/login endpoint
 * and populates the in-memory SessionContext with the issued JWT token.
 */
public class AuthService {

    private final ApiClient apiClient;
    private final SessionContext sessionContext;

    public AuthService(ApiClient apiClient, SessionContext sessionContext) {
        this.apiClient = apiClient;
        this.sessionContext = sessionContext;
    }

    public SessionContext.UserSession login(String username, String password) throws ApiException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ApiException("Please enter both username and password.", 400);
        }

        LoginResponse response = apiClient.post(
                "/api/auth/login",
                new LoginRequest(username.trim(), password),
                LoginResponse.class,
                false
        );

        if (response == null || response.getToken() == null || response.getToken().isBlank()) {
            throw new ApiException("Authentication failed: server did not return an access token.", 401);
        }

        UserDto nested = response.getUser();
        Long userId = nested != null && nested.getId() != null ? nested.getId() : response.getId();
        String resolvedUsername = nested != null && nested.getUsername() != null
                ? nested.getUsername()
                : (response.getUsername() != null ? response.getUsername() : username.trim());
        String fullName = nested != null && nested.getFullName() != null
                ? nested.getFullName()
                : response.getFullName();
        String email = nested != null && nested.getEmail() != null
                ? nested.getEmail()
                : response.getEmail();
        Long deptId = nested != null && nested.getDepartmentId() != null
                ? nested.getDepartmentId()
                : response.getDepartmentId();
        String deptName = nested != null && nested.getDepartmentName() != null
                ? nested.getDepartmentName()
                : response.getDepartmentName();

        String rawRole = nested != null ? nested.getRole() : response.getRole();
        if ((rawRole == null || rawRole.isBlank()) && response.getRoles() != null && !response.getRoles().isEmpty()) {
            rawRole = response.getRoles().get(0);
        }
        UserRole role = UserRole.fromString(rawRole);

        Set<String> permissions = nested != null && nested.getPermissions() != null
                ? nested.getPermissions()
                : response.getPermissions();

        SessionContext.UserSession session = new SessionContext.UserSession(
                userId,
                resolvedUsername,
                fullName,
                email,
                deptId,
                deptName,
                role,
                permissions
        );
        sessionContext.startSession(response.getToken(), session);
        return session;
    }

    public void logout() {
        try {
            if (sessionContext.isAuthenticated()) {
                apiClient.postVoid("/api/auth/logout", null);
            }
        } catch (ApiException ignored) {
            // Stateless JWT logout may return 404/204; always clear local session
        } finally {
            sessionContext.clear();
        }
    }
}
