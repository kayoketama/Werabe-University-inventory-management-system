package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DepartmentDAO {
    private final ConnectionProvider connections;

    public DepartmentDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public DepartmentDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<Department> findAll() throws SQLException {
        String sql = "SELECT * FROM departments ORDER BY department_name ASC";
        List<Department> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Department d = new Department();
                d.setDepartmentId(rs.getInt("department_id"));
                d.setDepartmentName(rs.getString("department_name"));
                d.setDepartmentCode(rs.getString("department_code"));
                d.setFacultyCollege(rs.getString("faculty_college"));
                d.setHeadOfDepartment(rs.getString("head_of_department"));
                d.setContact(rs.getString("contact"));
                d.setLocation(rs.getString("location"));
                list.add(d);
            }
        }
        return list;
    }

    public void insert(Department dept) throws SQLException {
        String sql = """
            INSERT INTO departments (department_name, department_code, faculty_college, head_of_department, contact, location)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dept.getDepartmentName());
            ps.setString(2, dept.getDepartmentCode());
            ps.setString(3, dept.getFacultyCollege());
            ps.setString(4, dept.getHeadOfDepartment());
            ps.setString(5, dept.getContact());
            ps.setString(6, dept.getLocation());
            ps.executeUpdate();
        }
    }

    public void update(Department dept) throws SQLException {
        String sql = """
            UPDATE departments
            SET department_name = ?, department_code = ?, faculty_college = ?, head_of_department = ?, contact = ?, location = ?
            WHERE department_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dept.getDepartmentName());
            ps.setString(2, dept.getDepartmentCode());
            ps.setString(3, dept.getFacultyCollege());
            ps.setString(4, dept.getHeadOfDepartment());
            ps.setString(5, dept.getContact());
            ps.setString(6, dept.getLocation());
            ps.setInt(7, dept.getDepartmentId());
            ps.executeUpdate();
        }
    }

    public void delete(int departmentId) throws SQLException {
        String sql = "DELETE FROM departments WHERE department_id = ?";
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            ps.executeUpdate();
        }
    }
}
