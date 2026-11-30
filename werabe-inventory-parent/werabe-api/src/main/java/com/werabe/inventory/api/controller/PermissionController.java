package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.permission.PermissionResponse;
import com.werabe.inventory.api.service.PermissionApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    private final PermissionApiService permissionApiService;

    public PermissionController(PermissionApiService permissionApiService) {
        this.permissionApiService = permissionApiService;
    }

    @GetMapping
    public List<PermissionResponse> getPermissions() throws SQLException {
        return permissionApiService.getPermissions();
    }

    @GetMapping("/{id}")
    public PermissionResponse getPermission(@PathVariable int id) throws SQLException {
        return permissionApiService.getPermission(id);
    }
}
