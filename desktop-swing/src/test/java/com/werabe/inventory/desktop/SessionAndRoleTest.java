package com.werabe.inventory.desktop;

import com.werabe.inventory.desktop.auth.SessionContext;
import com.werabe.inventory.desktop.auth.SessionContext.UserSession;
import com.werabe.inventory.desktop.auth.UserRole;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionAndRoleTest {

    @Test
    void normalizesSpringSecurityRolePrefixes() {
        assertEquals(UserRole.ADMIN, UserRole.fromString("ROLE_ADMIN"));
        assertEquals(UserRole.INVENTORY_MANAGER, UserRole.fromString("role_inventory_manager"));
        assertEquals(UserRole.DEPARTMENT_MANAGER, UserRole.fromString("DEPARTMENT_MANAGER"));
        assertEquals(UserRole.STAFF, UserRole.fromString("unknown_role"));
    }

    @Test
    void enforcesRoleCapabilitiesAccurately() {
        assertTrue(UserRole.ADMIN.canManageUsers());
        assertTrue(UserRole.ADMIN.canManageInventory());
        assertTrue(UserRole.ADMIN.canViewAuditLogs());

        assertFalse(UserRole.INVENTORY_MANAGER.canManageUsers());
        assertTrue(UserRole.INVENTORY_MANAGER.canManageInventory());
        assertTrue(UserRole.INVENTORY_MANAGER.canManageStock());

        assertFalse(UserRole.DEPARTMENT_MANAGER.canManageInventory());
        assertTrue(UserRole.DEPARTMENT_MANAGER.canApproveRequests());
        assertTrue(UserRole.DEPARTMENT_MANAGER.canViewReports());

        assertFalse(UserRole.STAFF.canApproveRequests());
        assertFalse(UserRole.STAFF.canManageStock());
        assertFalse(UserRole.STAFF.canViewReports());
    }

    @Test
    void sessionContextStoresAndClearsJwtInMemory() {
        SessionContext ctx = new SessionContext();
        assertFalse(ctx.isAuthenticated());

        UserSession user = new UserSession(1L, "abebe", "Abebe Bikila", "abebe@wru.edu.et",
                2L, "Computer Science", UserRole.INVENTORY_MANAGER, Set.of("MANAGE_INVENTORY"));
        ctx.startSession("jwt-token-123", user);

        assertTrue(ctx.isAuthenticated());
        assertEquals("jwt-token-123", ctx.getJwtToken());
        assertEquals(UserRole.INVENTORY_MANAGER, ctx.getCurrentRole());

        ctx.clear();
        assertFalse(ctx.isAuthenticated());
        assertNull(ctx.getJwtToken());
        assertNull(ctx.getCurrentUser());
    }
}
