package com.werabe.inventory.desktop.auth;

import java.util.Locale;

/**
 * Institutional roles enforced by the Spring Boot backend and reflected in the Swing UI.
 */
public enum UserRole {
    ADMIN,
    INVENTORY_MANAGER,
    DEPARTMENT_MANAGER,
    STAFF;

    public static UserRole fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return STAFF;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring(5);
        }
        return switch (normalized) {
            case "ADMIN", "ADMINISTRATOR", "SUPER_ADMIN" -> ADMIN;
            case "INVENTORY_MANAGER", "STORE_MANAGER", "MANAGER_INVENTORY" -> INVENTORY_MANAGER;
            case "DEPARTMENT_MANAGER", "DEPT_MANAGER", "HEAD_OF_DEPARTMENT" -> DEPARTMENT_MANAGER;
            default -> STAFF;
        };
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }

    public boolean canManageInventory() {
        return this == ADMIN || this == INVENTORY_MANAGER;
    }

    public boolean canManageMasterData() {
        return this == ADMIN || this == INVENTORY_MANAGER;
    }

    public boolean canViewDepartmentsAndSuppliers() {
        return this == ADMIN || this == INVENTORY_MANAGER || this == DEPARTMENT_MANAGER;
    }

    public boolean canManageStock() {
        return this == ADMIN || this == INVENTORY_MANAGER;
    }

    public boolean canApproveRequests() {
        return this == ADMIN || this == INVENTORY_MANAGER || this == DEPARTMENT_MANAGER;
    }

    public boolean canCompleteRequests() {
        return this == ADMIN || this == INVENTORY_MANAGER;
    }

    public boolean canManageAssets() {
        return this == ADMIN || this == INVENTORY_MANAGER;
    }

    public boolean canViewReports() {
        return this == ADMIN || this == INVENTORY_MANAGER || this == DEPARTMENT_MANAGER;
    }

    public boolean canViewAuditLogs() {
        return this == ADMIN || this == INVENTORY_MANAGER;
    }

    public boolean canManageUsers() {
        return this == ADMIN;
    }
}
