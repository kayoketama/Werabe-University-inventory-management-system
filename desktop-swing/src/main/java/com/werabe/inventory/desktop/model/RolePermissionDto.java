package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

public class RolePermissionDto {
    @JsonAlias({"roleId"})
    private Long id;
    @JsonAlias({"roleName", "name"})
    private String roleName;
    private String description;
    private List<String> permissions;

    public RolePermissionDto() {}

    public RolePermissionDto(String roleName, String description, List<String> permissions) {
        this.roleName = roleName;
        this.description = description;
        this.permissions = permissions;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getPermissions() { return permissions; }
    public void setPermissions(List<String> permissions) { this.permissions = permissions; }
}
