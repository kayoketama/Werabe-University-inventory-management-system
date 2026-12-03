package com.werabe.inventory.desktop.auth;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * In-memory authentication session state for the running Swing client.
 * Holds only the active bearer token and authenticated user metadata (never plaintext passwords).
 */
public class SessionContext {

    public static class UserSession {
        private final Long userId;
        private final String username;
        private final String fullName;
        private final String email;
        private final Long departmentId;
        private final String departmentName;
        private final UserRole role;
        private final Set<String> permissions;

        public UserSession(
                Long userId,
                String username,
                String fullName,
                String email,
                Long departmentId,
                String departmentName,
                UserRole role,
                Set<String> permissions
        ) {
            this.userId = userId;
            this.username = username;
            this.fullName = fullName;
            this.email = email;
            this.departmentId = departmentId;
            this.departmentName = departmentName;
            this.role = role == null ? UserRole.STAFF : role;
            this.permissions = permissions == null
                    ? Collections.emptySet()
                    : Collections.unmodifiableSet(new HashSet<>(permissions));
        }

        public Long getUserId() { return userId; }
        public String getUsername() { return username; }
        public String getFullName() { return (fullName == null || fullName.isBlank()) ? username : fullName; }
        public String getEmail() { return email; }
        public Long getDepartmentId() { return departmentId; }
        public String getDepartmentName() { return departmentName; }
        public UserRole getRole() { return role; }
        public Set<String> getPermissions() { return permissions; }
    }

    private volatile String jwtToken;
    private volatile UserSession currentUser;

    public synchronized void startSession(String jwtToken, UserSession user) {
        this.jwtToken = jwtToken;
        this.currentUser = user;
    }

    public synchronized void clear() {
        this.jwtToken = null;
        this.currentUser = null;
    }

    public String getJwtToken() {
        return jwtToken;
    }

    public UserSession getCurrentUser() {
        return currentUser;
    }

    public boolean isAuthenticated() {
        return jwtToken != null && !jwtToken.isBlank() && currentUser != null;
    }

    public UserRole getCurrentRole() {
        return currentUser != null ? currentUser.getRole() : UserRole.STAFF;
    }
}
