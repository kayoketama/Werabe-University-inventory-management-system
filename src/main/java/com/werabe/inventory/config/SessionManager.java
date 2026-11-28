package com.werabe.inventory.config;

import com.werabe.inventory.model.User;

import java.util.Collections;
import java.util.Set;

/**
 * Holds authenticated user session state and enforces role-based access control.
 */
public final class SessionManager {

    private static User currentUser;
    private static Set<String> permissions = Collections.emptySet();
    private static boolean darkMode = false;

    private SessionManager() {
    }

    public static void startSession(User user, Set<String> userPermissions) {
        currentUser = user;
        permissions = userPermissions != null ? Set.copyOf(userPermissions) : Collections.emptySet();
    }

    public static void clearSession() {
        currentUser = null;
        permissions = Collections.emptySet();
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isAuthenticated() {
        return currentUser != null;
    }

    public static String getCurrentRole() {
        return currentUser != null && currentUser.getRoleName() != null
                ? currentUser.getRoleName()
                : "STAFF";
    }

    public static boolean hasRole(String... allowedRoles) {
        if (currentUser == null || currentUser.getRoleName() == null) {
            return false;
        }
        for (String role : allowedRoles) {
            if (currentUser.getRoleName().equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasPermission(String permissionCode) {
        return hasRole("ADMIN") || permissions.contains(permissionCode);
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static void setDarkMode(boolean darkMode) {
        SessionManager.darkMode = darkMode;
    }
}
