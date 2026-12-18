package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.DamagedItem;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DamagedItemDAO {
    private final ConnectionProvider connections;

    public DamagedItemDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public DamagedItemDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<DamagedItem> findAll() throws SQLException {
        String sql = """
            SELECT d.*, i.item_name
            FROM damaged_items d
            JOIN items i ON d.item_id = i.item_id
            ORDER BY d.damage_date DESC, d.damage_id DESC
            """;
        List<DamagedItem> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DamagedItem d = new DamagedItem();
                d.setDamageId(rs.getInt("damage_id"));
                d.setItemId(rs.getInt("item_id"));
                d.setItemName(rs.getString("item_name"));
                d.setQuantity(rs.getInt("quantity"));
                d.setDamageType(rs.getString("damage_type"));
                d.setDescription(rs.getString("description"));
                d.setReportedBy(rs.getString("reported_by"));
                d.setDate(rs.getDate("damage_date").toLocalDate());
                d.setEstimatedLoss(rs.getBigDecimal("estimated_loss"));
                d.setActionTaken(rs.getString("action_taken"));
                list.add(d);
            }
        }
        return list;
    }

    public void recordDamageAtomic(DamagedItem damaged, int recordedByUserId) throws SQLException {
        String checkQty = "SELECT quantity FROM items WHERE item_id = ? FOR UPDATE";
        String insertDamage = """
            INSERT INTO damaged_items (item_id, quantity, damage_type, description, reported_by, damage_date, estimated_loss, action_taken, recorded_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        String updateItem = """
            UPDATE items
            SET quantity = CASE WHEN (quantity - ?) < 0 THEN 0 ELSE (quantity - ?) END,
                status = CASE
                    WHEN (quantity - ?) <= 0 THEN 'Damaged'
                    WHEN (quantity - ?) <= min_stock_level THEN 'Low Stock'
                    ELSE status
                END
            WHERE item_id = ?
            """;
        String insertTx = """
            INSERT INTO stock_transactions (item_id, transaction_type, quantity, reference_number, performed_by, notes)
            VALUES (?, 'DAMAGE', ?, ?, ?, ?)
            """;

        Connection conn = null;
        try {
            conn = connections.getConnection();
            conn.setAutoCommit(false);

            int currentQty;
            try (PreparedStatement ps = conn.prepareStatement(checkQty)) {
                ps.setInt(1, damaged.getItemId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Item not found.");
                    currentQty = rs.getInt("quantity");
                }
            }
            if (currentQty < damaged.getQuantity()) {
                throw new IllegalStateException("Damaged quantity cannot exceed current available stock.");
            }

            try (PreparedStatement ps = conn.prepareStatement(insertDamage)) {
                ps.setInt(1, damaged.getItemId());
                ps.setInt(2, damaged.getQuantity());
                ps.setString(3, damaged.getDamageType());
                ps.setString(4, damaged.getDescription());
                ps.setString(5, damaged.getReportedBy());
                ps.setDate(6, Date.valueOf(damaged.getDate()));
                ps.setBigDecimal(7, damaged.getEstimatedLoss());
                ps.setString(8, damaged.getActionTaken());
                ps.setInt(9, recordedByUserId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(updateItem)) {
                ps.setInt(1, damaged.getQuantity());
                ps.setInt(2, damaged.getQuantity());
                ps.setInt(3, damaged.getQuantity());
                ps.setInt(4, damaged.getQuantity());
                ps.setInt(5, damaged.getItemId());
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(insertTx)) {
                ps.setInt(1, damaged.getItemId());
                ps.setInt(2, damaged.getQuantity());
                ps.setString(3, "DMG-" + damaged.getDate());
                ps.setInt(4, recordedByUserId);
                ps.setString(5, damaged.getDamageType() + ": " + damaged.getActionTaken());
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
