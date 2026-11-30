package com.werabe.inventory.dao;

import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.Permission;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Framework-neutral read access to the existing permissions table.
 */
public class PermissionDAO {
    private final ConnectionProvider connections;

    public PermissionDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public PermissionDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    public List<Permission> findAll() throws SQLException {
        String sql = """
            SELECT permission_id, permission_code, description
            FROM permissions
            ORDER BY permission_code
            """;
        List<Permission> permissions = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                permissions.add(mapPermission(rs));
            }
        }
        return permissions;
    }

    public Optional<Permission> findById(int permissionId) throws SQLException {
        String sql = """
            SELECT permission_id, permission_code, description
            FROM permissions
            WHERE permission_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, permissionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPermission(rs));
                }
            }
        }
        return Optional.empty();
    }

    private static Permission mapPermission(ResultSet rs) throws SQLException {
        return new Permission(
                rs.getInt("permission_id"),
                rs.getString("permission_code"),
                rs.getString("description")
        );
    }
}
