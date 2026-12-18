package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.IssuedItem;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class IssueDAO {
    private final ConnectionProvider connections;

    public IssueDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public IssueDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<IssuedItem> findAll() throws SQLException {
        String sql = """
            SELECT ii.*, i.item_name, e.full_name AS employee_name,
                   d.department_name, u.full_name AS issued_by_name
            FROM issued_items ii
            JOIN items i ON ii.item_id = i.item_id
            JOIN employees e ON ii.employee_id = e.employee_id
            JOIN departments d ON ii.department_id = d.department_id
            JOIN users u ON ii.issued_by = u.user_id
            ORDER BY ii.issue_date DESC, ii.issue_id DESC
            """;
        List<IssuedItem> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                IssuedItem item = new IssuedItem();
                item.setIssueId(rs.getInt("issue_id"));
                item.setItemId(rs.getInt("item_id"));
                item.setItemName(rs.getString("item_name"));
                item.setEmployeeId(rs.getInt("employee_id"));
                item.setEmployeeName(rs.getString("employee_name"));
                item.setDepartmentId(rs.getInt("department_id"));
                item.setDepartmentName(rs.getString("department_name"));
                item.setQuantity(rs.getInt("quantity"));
                item.setIssueDate(rs.getDate("issue_date").toLocalDate());
                Date expected = rs.getDate("expected_return_date");
                if (expected != null) item.setExpectedReturnDate(expected.toLocalDate());
                item.setIssuedBy(rs.getInt("issued_by"));
                item.setIssuedByName(rs.getString("issued_by_name"));
                item.setStatus(rs.getString("status"));
                item.setNotes(rs.getString("notes"));
                list.add(item);
            }
        }
        return list;
    }

    public int issueItemAtomic(IssuedItem issue) throws SQLException {
        String checkQty = "SELECT quantity FROM items WHERE item_id = ? FOR UPDATE";
        String insertIssue = """
            INSERT INTO issued_items (item_id, employee_id, department_id, quantity, issue_date, expected_return_date, issued_by, status, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'Active', ?)
            """;
        String deductItem = """
            UPDATE items
            SET quantity = quantity - ?,
                status = CASE
                    WHEN (quantity - ?) <= 0 THEN 'Out of Stock'
                    WHEN (quantity - ?) <= min_stock_level THEN 'Low Stock'
                    ELSE 'Available'
                END
            WHERE item_id = ?
            """;
        String insertTx = """
            INSERT INTO stock_transactions (item_id, transaction_type, quantity, reference_number, performed_by, notes)
            VALUES (?, 'ISSUE', ?, ?, ?, ?)
            """;

        Connection conn = null;
        try {
            conn = connections.getConnection();
            conn.setAutoCommit(false);

            int currentQty;
            try (PreparedStatement ps = conn.prepareStatement(checkQty)) {
                ps.setInt(1, issue.getItemId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Selected item does not exist.");
                    currentQty = rs.getInt("quantity");
                }
            }
            if (currentQty < issue.getQuantity()) {
                throw new IllegalStateException("Insufficient stock.");
            }

            int issueId;
            try (PreparedStatement ps = conn.prepareStatement(insertIssue, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, issue.getItemId());
                ps.setInt(2, issue.getEmployeeId());
                ps.setInt(3, issue.getDepartmentId());
                ps.setInt(4, issue.getQuantity());
                ps.setDate(5, Date.valueOf(issue.getIssueDate()));
                if (issue.getExpectedReturnDate() != null) {
                    ps.setDate(6, Date.valueOf(issue.getExpectedReturnDate()));
                } else {
                    ps.setNull(6, java.sql.Types.DATE);
                }
                ps.setInt(7, issue.getIssuedBy());
                ps.setString(8, issue.getNotes());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Failed to create issue record.");
                    issueId = keys.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(deductItem)) {
                ps.setInt(1, issue.getQuantity());
                ps.setInt(2, issue.getQuantity());
                ps.setInt(3, issue.getQuantity());
                ps.setInt(4, issue.getItemId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(insertTx)) {
                ps.setInt(1, issue.getItemId());
                ps.setInt(2, issue.getQuantity());
                ps.setString(3, "ISS-" + issueId);
                ps.setInt(4, issue.getIssuedBy());
                ps.setString(5, "Asset issued to employee ID " + issue.getEmployeeId());
                ps.executeUpdate();
            }

            conn.commit();
            return issueId;
        } catch (SQLException | RuntimeException ex) {
            DatabaseConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    public void markOverdueItems() throws SQLException {
        String sql = """
            UPDATE issued_items
            SET status = 'Overdue'
            WHERE status = 'Active' AND expected_return_date IS NOT NULL AND expected_return_date < CURRENT_DATE
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }
}
