package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.StockTransaction;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class StockDAO {
    private final ConnectionProvider connections;

    public StockDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public StockDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<StockTransaction> findAllTransactions() throws SQLException {
        String sql = """
            SELECT st.*, i.item_name, i.item_code, u.full_name AS performed_by_name,
                   d.department_name, s.company_name AS supplier_name, so.purpose
            FROM stock_transactions st
            JOIN items i ON st.item_id = i.item_id
            JOIN users u ON st.performed_by = u.user_id
            LEFT JOIN stock_out so ON st.transaction_id = so.transaction_id
            LEFT JOIN departments d ON so.department_id = d.department_id
            LEFT JOIN stock_in si ON st.transaction_id = si.transaction_id
            LEFT JOIN suppliers s ON si.supplier_id = s.supplier_id
            ORDER BY st.transaction_date DESC, st.transaction_id DESC
            """;
        List<StockTransaction> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                StockTransaction tx = new StockTransaction();
                tx.setTransactionId(rs.getInt("transaction_id"));
                tx.setItemId(rs.getInt("item_id"));
                tx.setItemName(rs.getString("item_name"));
                tx.setItemCode(rs.getString("item_code"));
                tx.setTransactionType(rs.getString("transaction_type"));
                tx.setQuantity(rs.getInt("quantity"));
                tx.setReferenceNumber(rs.getString("reference_number"));
                tx.setTransactionDate(rs.getTimestamp("transaction_date").toLocalDateTime());
                tx.setPerformedBy(rs.getInt("performed_by"));
                tx.setPerformedByName(rs.getString("performed_by_name"));
                tx.setDepartmentName(rs.getString("department_name"));
                tx.setSupplierName(rs.getString("supplier_name"));
                tx.setPurpose(rs.getString("purpose"));
                tx.setNotes(rs.getString("notes"));
                list.add(tx);
            }
        }
        return list;
    }

    public void recordStockIn(int itemId, int quantity, Integer supplierId, String referenceNumber,
                              LocalDate date, String receivedBy, int performedByUserId, String notes) throws SQLException {
        String insertTx = """
            INSERT INTO stock_transactions (item_id, transaction_type, quantity, reference_number, performed_by, notes)
            VALUES (?, 'STOCK_IN', ?, ?, ?, ?)
            """;
        String insertStockIn = """
            INSERT INTO stock_in (transaction_id, item_id, quantity, supplier_id, reference_number, stock_in_date, received_by, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        String updateItem = """
            UPDATE items
            SET quantity = quantity + ?,
                status = CASE
                    WHEN (quantity + ?) <= 0 THEN 'Out of Stock'
                    WHEN (quantity + ?) <= min_stock_level THEN 'Low Stock'
                    ELSE 'Available'
                END
            WHERE item_id = ?
            """;

        Connection conn = null;
        try {
            conn = connections.getConnection();
            conn.setAutoCommit(false);

            int txId;
            try (PreparedStatement ps = conn.prepareStatement(insertTx, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, itemId);
                ps.setInt(2, quantity);
                ps.setString(3, referenceNumber);
                ps.setInt(4, performedByUserId);
                ps.setString(5, notes);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Could not generate transaction ID.");
                    txId = keys.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertStockIn)) {
                ps.setInt(1, txId);
                ps.setInt(2, itemId);
                ps.setInt(3, quantity);
                if (supplierId != null) ps.setInt(4, supplierId); else ps.setNull(4, java.sql.Types.INTEGER);
                ps.setString(5, referenceNumber);
                ps.setDate(6, Date.valueOf(date));
                ps.setString(7, receivedBy);
                ps.setString(8, notes);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(updateItem)) {
                ps.setInt(1, quantity);
                ps.setInt(2, quantity);
                ps.setInt(3, quantity);
                ps.setInt(4, itemId);
                ps.executeUpdate();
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

    public void recordStockOut(int itemId, int quantity, int departmentId, String requestedBy,
                               String approvedBy, LocalDate date, String purpose, int performedByUserId,
                               String referenceNumber, String notes) throws SQLException {
        String checkStock = "SELECT quantity FROM items WHERE item_id = ? FOR UPDATE";
        String insertTx = """
            INSERT INTO stock_transactions (item_id, transaction_type, quantity, reference_number, performed_by, notes)
            VALUES (?, 'STOCK_OUT', ?, ?, ?, ?)
            """;
        String insertStockOut = """
            INSERT INTO stock_out (transaction_id, item_id, quantity, department_id, requested_by, approved_by, stock_out_date, purpose, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        String updateItem = """
            UPDATE items
            SET quantity = quantity - ?,
                status = CASE
                    WHEN (quantity - ?) <= 0 THEN 'Out of Stock'
                    WHEN (quantity - ?) <= min_stock_level THEN 'Low Stock'
                    ELSE 'Available'
                END
            WHERE item_id = ?
            """;

        Connection conn = null;
        try {
            conn = connections.getConnection();
            conn.setAutoCommit(false);

            int currentQty = 0;
            try (PreparedStatement ps = conn.prepareStatement(checkStock)) {
                ps.setInt(1, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Item not found.");
                    currentQty = rs.getInt("quantity");
                }
            }
            if (currentQty < quantity) {
                throw new IllegalStateException("Insufficient stock.");
            }

            int txId;
            try (PreparedStatement ps = conn.prepareStatement(insertTx, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, itemId);
                ps.setInt(2, quantity);
                ps.setString(3, referenceNumber);
                ps.setInt(4, performedByUserId);
                ps.setString(5, notes);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Could not generate transaction ID.");
                    txId = keys.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertStockOut)) {
                ps.setInt(1, txId);
                ps.setInt(2, itemId);
                ps.setInt(3, quantity);
                ps.setInt(4, departmentId);
                ps.setString(5, requestedBy);
                ps.setString(6, approvedBy);
                ps.setDate(7, Date.valueOf(date));
                ps.setString(8, purpose);
                ps.setString(9, notes);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(updateItem)) {
                ps.setInt(1, quantity);
                ps.setInt(2, quantity);
                ps.setInt(3, quantity);
                ps.setInt(4, itemId);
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
