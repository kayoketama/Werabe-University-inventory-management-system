package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.Item;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ItemDAO {
    private final ConnectionProvider connections;

    public ItemDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public ItemDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    private static final String BASE_SELECT = """
        SELECT i.*, c.category_name, d.department_name, s.company_name AS supplier_name
        FROM items i
        JOIN categories c ON i.category_id = c.category_id
        JOIN departments d ON i.department_id = d.department_id
        LEFT JOIN suppliers s ON i.supplier_id = s.supplier_id
        """;

    public List<Item> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY i.last_updated DESC, i.item_id DESC";
        List<Item> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapItem(rs));
            }
        }
        return list;
    }

    public Optional<Item> findById(int itemId) throws SQLException {
        String sql = BASE_SELECT + " WHERE i.item_id = ?";
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapItem(rs));
            }
        }
        return Optional.empty();
    }

    public boolean existsByCode(String itemCode, Integer excludeItemId) throws SQLException {
        String sql = excludeItemId == null
                ? "SELECT 1 FROM items WHERE item_code = ?"
                : "SELECT 1 FROM items WHERE item_code = ? AND item_id <> ?";
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemCode);
            if (excludeItemId != null) ps.setInt(2, excludeItemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Item item) throws SQLException {
        String sql = """
            INSERT INTO items (item_code, item_name, category_id, description, quantity, unit, unit_price,
                               min_stock_level, max_stock_level, location_text, department_id, supplier_id,
                               item_condition, status, date_added)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindItemParams(ps, item);
            ps.setDate(15, Date.valueOf(item.getDateAdded()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void update(Item item) throws SQLException {
        String sql = """
            UPDATE items
            SET item_code = ?, item_name = ?, category_id = ?, description = ?, quantity = ?, unit = ?,
                unit_price = ?, min_stock_level = ?, max_stock_level = ?, location_text = ?, department_id = ?,
                supplier_id = ?, item_condition = ?, status = ?
            WHERE item_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindItemParams(ps, item);
            ps.setInt(15, item.getItemId());
            ps.executeUpdate();
        }
    }

    public void delete(int itemId) throws SQLException {
        String sql = "DELETE FROM items WHERE item_id = ?";
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            ps.executeUpdate();
        }
    }

    public List<Item> findLowOrOutOfStock() throws SQLException {
        String sql = BASE_SELECT + " WHERE i.quantity <= i.min_stock_level ORDER BY i.quantity ASC";
        List<Item> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapItem(rs));
            }
        }
        return list;
    }

    private void bindItemParams(PreparedStatement ps, Item item) throws SQLException {
        ps.setString(1, item.getItemCode());
        ps.setString(2, item.getItemName());
        ps.setInt(3, item.getCategoryId());
        ps.setString(4, item.getDescription());
        ps.setInt(5, item.getQuantity());
        ps.setString(6, item.getUnit());
        ps.setBigDecimal(7, item.getUnitPrice());
        ps.setInt(8, item.getMinStockLevel());
        ps.setInt(9, item.getMaxStockLevel());
        ps.setString(10, item.getLocation());
        ps.setInt(11, item.getDepartmentId());
        if (item.getSupplierId() != null) {
            ps.setInt(12, item.getSupplierId());
        } else {
            ps.setNull(12, java.sql.Types.INTEGER);
        }
        ps.setString(13, item.getCondition());
        ps.setString(14, item.getStatus());
    }

    private Item mapItem(ResultSet rs) throws SQLException {
        Item item = new Item();
        item.setItemId(rs.getInt("item_id"));
        item.setItemCode(rs.getString("item_code"));
        item.setItemName(rs.getString("item_name"));
        item.setCategoryId(rs.getInt("category_id"));
        item.setCategoryName(rs.getString("category_name"));
        item.setDescription(rs.getString("description"));
        item.setQuantity(rs.getInt("quantity"));
        item.setUnit(rs.getString("unit"));
        item.setUnitPrice(rs.getBigDecimal("unit_price"));
        item.setTotalValue(rs.getBigDecimal("total_value"));
        item.setMinStockLevel(rs.getInt("min_stock_level"));
        item.setMaxStockLevel(rs.getInt("max_stock_level"));
        item.setLocation(rs.getString("location_text"));
        item.setDepartmentId(rs.getInt("department_id"));
        item.setDepartmentName(rs.getString("department_name"));
        int suppId = rs.getInt("supplier_id");
        item.setSupplierId(rs.wasNull() ? null : suppId);
        item.setSupplierName(rs.getString("supplier_name"));
        item.setCondition(rs.getString("item_condition"));
        item.setStatus(rs.getString("status"));
        Date added = rs.getDate("date_added");
        if (added != null) item.setDateAdded(added.toLocalDate());
        Timestamp updated = rs.getTimestamp("last_updated");
        if (updated != null) item.setLastUpdated(updated.toLocalDateTime());
        return item;
    }
}
