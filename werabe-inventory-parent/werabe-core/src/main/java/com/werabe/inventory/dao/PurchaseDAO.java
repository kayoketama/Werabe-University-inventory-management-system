package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.Purchase;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PurchaseDAO {
    private final ConnectionProvider connections;

    public PurchaseDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public PurchaseDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<Purchase> findAll() throws SQLException {
        String sql = """
            SELECT p.purchase_id, p.supplier_id, s.company_name AS supplier_name,
                   p.purchase_date, p.invoice_number, p.total_amount, p.payment_status,
                   p.received_by, u.full_name AS received_by_name, p.notes,
                   pi.item_id, i.item_name, pi.quantity, pi.unit_price
            FROM purchases p
            JOIN suppliers s ON p.supplier_id = s.supplier_id
            JOIN users u ON p.received_by = u.user_id
            LEFT JOIN purchase_items pi ON p.purchase_id = pi.purchase_id
            LEFT JOIN items i ON pi.item_id = i.item_id
            ORDER BY p.purchase_date DESC, p.purchase_id DESC
            """;
        List<Purchase> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Purchase p = new Purchase();
                p.setPurchaseId(rs.getInt("purchase_id"));
                p.setSupplierId(rs.getInt("supplier_id"));
                p.setSupplierName(rs.getString("supplier_name"));
                p.setPurchaseDate(rs.getDate("purchase_date").toLocalDate());
                p.setInvoiceNumber(rs.getString("invoice_number"));
                p.setTotalAmount(rs.getBigDecimal("total_amount"));
                p.setPaymentStatus(rs.getString("payment_status"));
                p.setReceivedBy(rs.getInt("received_by"));
                p.setReceivedByName(rs.getString("received_by_name"));
                p.setNotes(rs.getString("notes"));
                p.setItemId(rs.getInt("item_id"));
                p.setItemName(rs.getString("item_name"));
                p.setQuantity(rs.getInt("quantity"));
                BigDecimal up = rs.getBigDecimal("unit_price");
                p.setUnitPrice(up != null ? up : BigDecimal.ZERO);
                list.add(p);
            }
        }
        return list;
    }

    public int recordPurchaseAtomic(Purchase purchase) throws SQLException {
        String insertPurchase = """
            INSERT INTO purchases (supplier_id, purchase_date, invoice_number, total_amount, payment_status, received_by, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        String insertPurchaseItem = """
            INSERT INTO purchase_items (purchase_id, item_id, quantity, unit_price)
            VALUES (?, ?, ?, ?)
            """;
        String updateItem = """
            UPDATE items
            SET quantity = quantity + ?, unit_price = ?,
                status = CASE
                    WHEN (quantity + ?) <= 0 THEN 'Out of Stock'
                    WHEN (quantity + ?) <= min_stock_level THEN 'Low Stock'
                    ELSE 'Available'
                END
            WHERE item_id = ?
            """;
        String insertTx = """
            INSERT INTO stock_transactions (item_id, transaction_type, quantity, reference_number, performed_by, notes)
            VALUES (?, 'STOCK_IN', ?, ?, ?, ?)
            """;

        Connection conn = null;
        try {
            conn = connections.getConnection();
            conn.setAutoCommit(false);

            BigDecimal computedTotal = purchase.getUnitPrice().multiply(BigDecimal.valueOf(purchase.getQuantity()));
            purchase.setTotalAmount(computedTotal);

            int purchaseId;
            try (PreparedStatement ps = conn.prepareStatement(insertPurchase, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, purchase.getSupplierId());
                ps.setDate(2, Date.valueOf(purchase.getPurchaseDate()));
                ps.setString(3, purchase.getInvoiceNumber());
                ps.setBigDecimal(4, computedTotal);
                ps.setString(5, purchase.getPaymentStatus());
                ps.setInt(6, purchase.getReceivedBy());
                ps.setString(7, purchase.getNotes());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Failed to create purchase record.");
                    purchaseId = keys.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertPurchaseItem)) {
                ps.setInt(1, purchaseId);
                ps.setInt(2, purchase.getItemId());
                ps.setInt(3, purchase.getQuantity());
                ps.setBigDecimal(4, purchase.getUnitPrice());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(updateItem)) {
                ps.setInt(1, purchase.getQuantity());
                ps.setBigDecimal(2, purchase.getUnitPrice());
                ps.setInt(3, purchase.getQuantity());
                ps.setInt(4, purchase.getQuantity());
                ps.setInt(5, purchase.getItemId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(insertTx)) {
                ps.setInt(1, purchase.getItemId());
                ps.setInt(2, purchase.getQuantity());
                ps.setString(3, purchase.getInvoiceNumber());
                ps.setInt(4, purchase.getReceivedBy());
                ps.setString(5, "Purchase received: " + purchase.getInvoiceNumber());
                ps.executeUpdate();
            }

            conn.commit();
            return purchaseId;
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
}
