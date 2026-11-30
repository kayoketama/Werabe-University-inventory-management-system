package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.ReturnedItem;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReturnDAO {
    private final ConnectionProvider connections;

    public ReturnDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public ReturnDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<ReturnedItem> findAll() throws SQLException {
        String sql = """
            SELECT ri.*, i.item_name, e.full_name AS returned_by_name
            FROM returned_items ri
            JOIN items i ON ri.item_id = i.item_id
            JOIN employees e ON ri.returned_by = e.employee_id
            ORDER BY ri.return_date DESC, ri.return_id DESC
            """;
        List<ReturnedItem> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ReturnedItem r = new ReturnedItem();
                r.setReturnId(rs.getInt("return_id"));
                r.setIssueId(rs.getInt("issue_id"));
                r.setItemId(rs.getInt("item_id"));
                r.setItemName(rs.getString("item_name"));
                r.setReturnedBy(rs.getInt("returned_by"));
                r.setReturnedByName(rs.getString("returned_by_name"));
                r.setReturnDate(rs.getDate("return_date").toLocalDate());
                r.setConditionBeforeReturn(rs.getString("condition_before"));
                r.setConditionAfterReturn(rs.getString("condition_after"));
                r.setRemarks(rs.getString("remarks"));
                list.add(r);
            }
        }
        return list;
    }

    public void recordReturnAtomic(ReturnedItem ret, int recordedByUserId) throws SQLException {
        String findIssue = "SELECT item_id, quantity, status FROM issued_items WHERE issue_id = ? FOR UPDATE";
        String insertReturn = """
            INSERT INTO returned_items (issue_id, item_id, returned_by, return_date, condition_before, condition_after, remarks, recorded_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        String updateIssue = "UPDATE issued_items SET status = 'Returned' WHERE issue_id = ?";
        String restoreStock = """
            UPDATE items
            SET quantity = quantity + ?,
                item_condition = ?,
                status = CASE
                    WHEN ? = 'Damaged' THEN 'Damaged'
                    WHEN (quantity + ?) <= min_stock_level THEN 'Low Stock'
                    ELSE 'Available'
                END
            WHERE item_id = ?
            """;
        String insertTx = """
            INSERT INTO stock_transactions (item_id, transaction_type, quantity, reference_number, performed_by, notes)
            VALUES (?, 'RETURN', ?, ?, ?, ?)
            """;

        Connection conn = null;
        try {
            conn = connections.getConnection();
            conn.setAutoCommit(false);

            int itemId;
            int qty;
            try (PreparedStatement ps = conn.prepareStatement(findIssue)) {
                ps.setInt(1, ret.getIssueId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Issue record not found.");
                    if ("Returned".equalsIgnoreCase(rs.getString("status"))) {
                        throw new IllegalStateException("This issued asset has already been returned.");
                    }
                    itemId = rs.getInt("item_id");
                    qty = rs.getInt("quantity");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertReturn)) {
                ps.setInt(1, ret.getIssueId());
                ps.setInt(2, itemId);
                ps.setInt(3, ret.getReturnedBy());
                ps.setDate(4, Date.valueOf(ret.getReturnDate()));
                ps.setString(5, ret.getConditionBeforeReturn());
                ps.setString(6, ret.getConditionAfterReturn());
                ps.setString(7, ret.getRemarks());
                ps.setInt(8, recordedByUserId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(updateIssue)) {
                ps.setInt(1, ret.getIssueId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(restoreStock)) {
                ps.setInt(1, qty);
                ps.setString(2, ret.getConditionAfterReturn());
                ps.setString(3, ret.getConditionAfterReturn());
                ps.setInt(4, qty);
                ps.setInt(5, itemId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(insertTx)) {
                ps.setInt(1, itemId);
                ps.setInt(2, qty);
                ps.setString(3, "RET-" + ret.getIssueId());
                ps.setInt(4, recordedByUserId);
                ps.setString(5, "Returned condition: " + ret.getConditionAfterReturn());
                ps.executeUpdate();
            }

            conn.commit();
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
}
