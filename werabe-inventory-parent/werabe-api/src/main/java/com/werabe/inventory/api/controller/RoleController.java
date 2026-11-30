package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.role.RoleResponse;
import com.werabe.inventory.api.service.RoleApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleApiService roleApiService;

    public RoleController(RoleApiService roleApiService) {
        this.roleApiService = roleApiService;
    }

    @GetMapping
    public List<RoleResponse> getRoles() throws SQLException {
        return roleApiService.getRoles();
    }

    @GetMapping("/{id}")
    public RoleResponse getRole(@PathVariable int id) throws SQLException {
        return roleApiService.getRole(id);
    }
}
