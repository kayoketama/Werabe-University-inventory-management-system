package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.permission.PermissionResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.dao.PermissionDAO;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over framework-neutral read access to the existing permissions
 * table. No assignment operation is exposed because core has none.
 */
@Service
public class PermissionApiService {

    private final PermissionDAO permissionDAO;
    private final AdminAccessGuard adminAccess;

    public PermissionApiService(PermissionDAO permissionDAO, AdminAccessGuard adminAccess) {
        this.permissionDAO = permissionDAO;
        this.adminAccess = adminAccess;
    }

    public List<PermissionResponse> getPermissions() throws SQLException {
        adminAccess.requireUserAdmin();
        return ApiDtoMapper.toPermissionResponses(permissionDAO.findAll());
    }

    public PermissionResponse getPermission(int permissionId) throws SQLException {
        adminAccess.requireUserAdmin();
        ApiInputValidator.requirePositiveId(permissionId, "permissionId");
        return permissionDAO.findById(permissionId)
                .map(ApiDtoMapper::toPermissionResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Permission not found"));
    }
}
