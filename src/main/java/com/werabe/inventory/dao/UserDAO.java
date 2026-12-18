package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class UserDAO {

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = """
            SELECT u.*, r.role_name, d.department_name
            FROM users u
            LEFT JOIN user_roles ur ON u.user_id = ur.user_id
            LEFT JOIN roles r ON ur.role_id = r.role_id
            LEFT JOIN departments d ON u.department_id = d.department_id
            WHERE u.username = ?
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Set<String> findPermissionsByUserId(int userId) throws SQLException {
        String sql = """
            SELECT p.permission_code
            FROM permissions p
            JOIN role_permissions rp ON p.permission_id = rp.permission_id
            JOIN user_roles ur ON rp.role_id = ur.role_id
            WHERE ur.user_id = ?
            """;
        Set<String> perms = new HashSet<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    perms.add(rs.getString("permission_code"));
                }
            }
        }
        return perms;
    }

    public List<User> findAll() throws SQLException {
        String sql = """
            SELECT u.*, r.role_name, d.department_name
            FROM users u
            LEFT JOIN user_roles ur ON u.user_id = ur.user_id
            LEFT JOIN roles r ON ur.role_id = r.role_id
            LEFT JOIN departments d ON u.department_id = d.department_id
            ORDER BY u.user_id DESC
            """;
        List<User> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapUser(rs));
            }
        }
        return list;
    }

    public int createUser(User user, String roleName) throws SQLException {
        String insertUserSql = """
            INSERT INTO users (username, password_hash, full_name, email, phone, department_id, status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        String roleIdSql = "SELECT role_id FROM roles WHERE UPPER(role_name) = UPPER(?)";
        String insertRoleSql = "INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)";

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int newUserId;
            try (PreparedStatement ps = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPasswordHash());
                ps.setString(3, user.getFullName());
                ps.setString(4, user.getEmail());
                ps.setString(5, user.getPhone());
                if (user.getDepartmentId() != null) {
                    ps.setInt(6, user.getDepartmentId());
                } else {
                    ps.setNull(6, java.sql.Types.INTEGER);
                }
                ps.setString(7, user.getStatus() != null ? user.getStatus() : "Active");
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Failed to retrieve generated user ID.");
                    newUserId = keys.getInt(1);
                }
            }

            int roleId;
            try (PreparedStatement ps = conn.prepareStatement(roleIdSql)) {
                ps.setString(1, roleName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Role not found in roles table: " + roleName);
                    }
                    roleId = rs.getInt("role_id");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertRoleSql)) {
                ps.setInt(1, newUserId);
                ps.setInt(2, roleId);
                ps.executeUpdate();
            }

            conn.commit();
            return newUserId;
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    public void updateUser(User user, String roleName) throws SQLException {
        String updateSql = """
            UPDATE users SET full_name = ?, email = ?, phone = ?, department_id = ?, status = ?
            WHERE user_id = ?
            """;

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, user.getFullName());
                ps.setString(2, user.getEmail());
                ps.setString(3, user.getPhone());
                if (user.getDepartmentId() != null) {
                    ps.setInt(4, user.getDepartmentId());
                } else {
                    ps.setNull(4, java.sql.Types.INTEGER);
                }
                ps.setString(5, user.getStatus());
                ps.setInt(6, user.getUserId());
                ps.executeUpdate();
            }

            int roleId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT role_id FROM roles WHERE UPPER(role_name) = UPPER(?)")) {
                ps.setString(1, roleName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Role not found in roles table: " + roleName);
                    }
                    roleId = rs.getInt("role_id");
                }
            }

            int updatedRows;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE user_roles SET role_id = ? WHERE user_id = ?")) {
                ps.setInt(1, roleId);
                ps.setInt(2, user.getUserId());
                updatedRows = ps.executeUpdate();
            }
            if (updatedRows == 0) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)")) {
                    ps.setInt(1, user.getUserId());
                    ps.setInt(2, roleId);
                    ps.executeUpdate();
                }
            }

            conn.commit();
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    public void updatePasswordHash(int userId, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateLastLogin(int userId) throws SQLException {
        String sql = "UPDATE users SET last_login = CURRENT_TIMESTAMP WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    public boolean existsByUsername(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countAdministrators() throws SQLException {
        String sql = """
            SELECT COUNT(*)
            FROM user_roles ur
            JOIN roles r ON ur.role_id = r.role_id
            WHERE UPPER(r.role_name) = 'ADMIN'
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        int deptId = rs.getInt("department_id");
        u.setDepartmentId(rs.wasNull() ? null : deptId);
        u.setDepartmentName(rs.getString("department_name"));
        u.setRoleName(rs.getString("role_name"));
        u.setStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("last_login");
        if (ts != null) u.setLastLogin(ts.toLocalDateTime());
        return u;
    }
}
