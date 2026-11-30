package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.DashboardMetrics;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {
    private final ConnectionProvider connections;

    public ReportDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public ReportDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public DashboardMetrics loadDashboardMetrics() throws SQLException {
        DashboardMetrics m = new DashboardMetrics();
        try (Connection conn = connections.getConnection()) {
            String kpiSql = """
                SELECT
                    COUNT(*) AS total_items,
                    SUM(CASE WHEN status = 'Available' THEN 1 ELSE 0 END) AS available_items,
                    SUM(CASE WHEN quantity <= min_stock_level THEN 1 ELSE 0 END) AS low_stock_items,
                    COALESCE(SUM(total_value), 0) AS total_value
                FROM items
                """;
            try (PreparedStatement ps = conn.prepareStatement(kpiSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    m.setTotalItems(rs.getInt("total_items"));
                    m.setAvailableItems(rs.getInt("available_items"));
                    m.setLowStockItems(rs.getInt("low_stock_items"));
                    BigDecimal val = rs.getBigDecimal("total_value");
                    m.setTotalInventoryValue(val != null ? val : BigDecimal.ZERO);
                }
            }

            m.setIssuedItems(querySingleInt(conn, "SELECT COALESCE(SUM(quantity), 0) FROM issued_items WHERE status IN ('Active', 'Overdue')"));
            m.setDamagedItems(querySingleInt(conn, "SELECT COALESCE(SUM(quantity), 0) FROM damaged_items"));
            m.setTotalDepartments(querySingleInt(conn, "SELECT COUNT(*) FROM departments"));
            m.setTotalSuppliers(querySingleInt(conn, "SELECT COUNT(*) FROM suppliers WHERE status = 'Active'"));

            String deptChartSql = """
                SELECT d.department_name, COALESCE(SUM(i.quantity), 0) AS qty
                FROM departments d
                LEFT JOIN items i ON d.department_id = i.department_id
                GROUP BY d.department_id, d.department_name
                ORDER BY qty DESC
                """;
            try (PreparedStatement ps = conn.prepareStatement(deptChartSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    m.getInventoryByDepartment().put(rs.getString("department_name"), rs.getInt("qty"));
                }
            }

            String catChartSql = """
                SELECT c.category_name, COALESCE(SUM(i.quantity), 0) AS qty
                FROM categories c
                LEFT JOIN items i ON c.category_id = i.category_id
                GROUP BY c.category_id, c.category_name
                HAVING qty > 0
                ORDER BY qty DESC
                """;
            try (PreparedStatement ps = conn.prepareStatement(catChartSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    m.getItemsByCategory().put(rs.getString("category_name"), rs.getInt("qty"));
                }
            }

            String monthlySql = """
                SELECT DATE_FORMAT(transaction_date, '%Y-%m') AS ym,
                       SUM(CASE WHEN transaction_type IN ('STOCK_IN', 'RETURN') THEN quantity ELSE 0 END) AS qty_in,
                       SUM(CASE WHEN transaction_type IN ('STOCK_OUT', 'ISSUE', 'DAMAGE') THEN quantity ELSE 0 END) AS qty_out
                FROM stock_transactions
                GROUP BY ym
                ORDER BY ym ASC
                LIMIT 12
                """;
            try (PreparedStatement ps = conn.prepareStatement(monthlySql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ym = rs.getString("ym");
                    m.getStockInMonthly().put(ym, rs.getInt("qty_in"));
                    m.getStockOutMonthly().put(ym, rs.getInt("qty_out"));
                }
            }
        }
        return m;
    }

    public List<List<String>> runTabularQuery(String sql) throws SQLException {
        List<List<String>> rows = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int cols = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                List<String> row = new ArrayList<>(cols);
                for (int i = 1; i <= cols; i++) {
                    Object obj = rs.getObject(i);
                    row.add(obj == null ? "" : obj.toString());
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private int querySingleInt(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
