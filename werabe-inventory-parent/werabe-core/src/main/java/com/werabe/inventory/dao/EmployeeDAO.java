package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {
    private final ConnectionProvider connections;

    public EmployeeDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public EmployeeDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<Employee> findAll() throws SQLException {
        String sql = """
            SELECT e.*, d.department_name
            FROM employees e
            JOIN departments d ON e.department_id = d.department_id
            ORDER BY e.full_name ASC
            """;
        List<Employee> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Employee e = new Employee();
                e.setEmployeeId(rs.getInt("employee_id"));
                e.setFullName(rs.getString("full_name"));
                e.setGender(rs.getString("gender"));
                e.setPhone(rs.getString("phone"));
                e.setEmail(rs.getString("email"));
                e.setPosition(rs.getString("position"));
                e.setDepartmentId(rs.getInt("department_id"));
                e.setDepartmentName(rs.getString("department_name"));
                e.setEmployeeType(rs.getString("employee_type"));
                e.setStatus(rs.getString("status"));
                list.add(e);
            }
        }
        return list;
    }

    public void insert(Employee emp) throws SQLException {
        String sql = """
            INSERT INTO employees (full_name, gender, phone, email, position, department_id, employee_type, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emp.getFullName());
            ps.setString(2, emp.getGender());
            ps.setString(3, emp.getPhone());
            ps.setString(4, emp.getEmail());
            ps.setString(5, emp.getPosition());
            ps.setInt(6, emp.getDepartmentId());
            ps.setString(7, emp.getEmployeeType());
            ps.setString(8, emp.getStatus());
            ps.executeUpdate();
        }
    }

    public void update(Employee emp) throws SQLException {
        String sql = """
            UPDATE employees
            SET full_name = ?, gender = ?, phone = ?, email = ?, position = ?, department_id = ?, employee_type = ?, status = ?
            WHERE employee_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emp.getFullName());
            ps.setString(2, emp.getGender());
            ps.setString(3, emp.getPhone());
            ps.setString(4, emp.getEmail());
            ps.setString(5, emp.getPosition());
            ps.setInt(6, emp.getDepartmentId());
            ps.setString(7, emp.getEmployeeType());
            ps.setString(8, emp.getStatus());
            ps.setInt(9, emp.getEmployeeId());
            ps.executeUpdate();
        }
    }

    public void delete(int employeeId) throws SQLException {
        String sql = "DELETE FROM employees WHERE employee_id = ?";
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.executeUpdate();
        }
    }
}
