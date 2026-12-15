package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.RolePermissionDto;
import com.werabe.inventory.desktop.model.UserDto;

import java.util.List;

/**
 * User account administration and RBAC roles/permissions retrieval backed by /api/users and /api/roles.
 */
public class UserService {

    private final ApiClient apiClient;

    public UserService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<UserDto> getAllUsers() throws ApiException {
        return apiClient.getList("/api/users", UserDto.class);
    }

    public UserDto createUser(UserDto user) throws ApiException {
        return apiClient.post("/api/users", toUserPayload(user, true), UserDto.class);
    }

    public UserDto updateUser(long id, UserDto user) throws ApiException {
        return apiClient.put("/api/users/" + id, toUserPayload(user, false), UserDto.class);
    }

    public void deleteUser(long id) throws ApiException {
        apiClient.delete("/api/users/" + id);
    }

    private static java.util.Map<String, Object> toUserPayload(UserDto user, boolean includeCredentials) {
        java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
        if (includeCredentials) {
            payload.put("username", user.getUsername());
            if (user.getPassword() != null && !user.getPassword().isBlank()) {
                payload.put("password", user.getPassword());
            }
        }
        payload.put("fullName", user.getFullName());
        payload.put("email", user.getEmail());
        payload.put("phone", user.getPhone());
        if (user.getDepartmentId() != null) {
            payload.put("departmentId", user.getDepartmentId());
        }
        payload.put("status", user.getStatus());
        payload.put("roleName", user.getRole());
        payload.put("role", user.getRole());
        return payload;
    }

    public List<RolePermissionDto> getRolesAndPermissions() throws ApiException {
        try {
            return apiClient.getList("/api/roles", RolePermissionDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404) {
                return List.of(
                        new RolePermissionDto("ADMIN", "Full system & security administration",
                                List.of("MANAGE_USERS", "MANAGE_INVENTORY", "APPROVE_REQUESTS", "VIEW_AUDIT_LOGS", "EXPORT_REPORTS")),
                        new RolePermissionDto("INVENTORY_MANAGER", "Central store, stock & procurement management",
                                List.of("MANAGE_INVENTORY", "STOCK_IN_OUT", "ISSUE_RETURN_DAMAGE", "APPROVE_REQUESTS", "VIEW_REPORTS")),
                        new RolePermissionDto("DEPARTMENT_MANAGER", "Departmental asset oversight & first-level approval",
                                List.of("VIEW_INVENTORY", "SUBMIT_REQUESTS", "APPROVE_DEPT_REQUESTS", "VIEW_REPORTS")),
                        new RolePermissionDto("STAFF", "Standard employee requisition & custody view",
                                List.of("VIEW_INVENTORY", "SUBMIT_REQUESTS", "VIEW_OWN_ISSUED_ITEMS"))
                );
            }
            throw ex;
        }
    }
}
