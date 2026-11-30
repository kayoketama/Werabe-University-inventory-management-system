package com.werabe.inventory.dao;

import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Framework-neutral read access to the existing roles table.
 */
public class RoleDAO {
    private final ConnectionProvider connections;

    public RoleDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public RoleDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    public List<Role> findAll() throws SQLException {
        String sql = """
            SELECT role_id, role_name, description
            FROM roles
            ORDER BY role_name
            """;
        List<Role> roles = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                roles.add(mapRole(rs));
            }
        }
        return roles;
    }

    public Optional<Role> findById(int roleId) throws SQLException {
        String sql = """
            SELECT role_id, role_name, description
            FROM roles
            WHERE role_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRole(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<Role> findByName(String roleName) throws SQLException {
        String sql = """
            SELECT role_id, role_name, description
            FROM roles
            WHERE role_name = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roleName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRole(rs));
                }
            }
        }
        return Optional.empty();
    }

    private static Role mapRole(ResultSet rs) throws SQLException {
        return new Role(
                rs.getInt("role_id"),
                rs.getString("role_name"),
                rs.getString("description")
        );
    }
}
