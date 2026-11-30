package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.role.RoleResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.dao.RoleDAO;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over framework-neutral read access to the existing roles table.
 * No role creation, update, or delete is exposed because core has no such operation.
 */
@Service
public class RoleApiService {

    private final RoleDAO roleDAO;
    private final AdminAccessGuard adminAccess;

    public RoleApiService(RoleDAO roleDAO, AdminAccessGuard adminAccess) {
        this.roleDAO = roleDAO;
        this.adminAccess = adminAccess;
    }

    public List<RoleResponse> getRoles() throws SQLException {
        adminAccess.requireUserAdmin();
        return ApiDtoMapper.toRoleResponses(roleDAO.findAll());
    }

    public RoleResponse getRole(int roleId) throws SQLException {
        adminAccess.requireUserAdmin();
        ApiInputValidator.requirePositiveId(roleId, "roleId");
        return roleDAO.findById(roleId)
                .map(ApiDtoMapper::toRoleResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
    }
}
