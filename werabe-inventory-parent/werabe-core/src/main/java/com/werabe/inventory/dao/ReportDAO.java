package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.DashboardMetrics;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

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
                HAVING COALESCE(SUM(i.quantity), 0) > 0
                ORDER BY qty DESC
                """;
            try (PreparedStatement ps = conn.prepareStatement(catChartSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    m.getItemsByCategory().put(rs.getString("category_name"), rs.getInt("qty"));
                }
            }

            // Aggregate monthly stock movements in Java for MySQL + Apache Derby compatibility
            String monthlySql = """
                SELECT transaction_date, transaction_type, quantity
                FROM stock_transactions
                ORDER BY transaction_date ASC
                """;
            Map<String, int[]> monthlyTotals = new TreeMap<>();
            try (PreparedStatement ps = conn.prepareStatement(monthlySql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("transaction_date");
                    if (ts == null) {
                        continue;
                    }
                    String ym = YearMonth.from(ts.toLocalDateTime()).toString();
                    String txType = rs.getString("transaction_type");
                    int qty = rs.getInt("quantity");
                    int[] buckets = monthlyTotals.computeIfAbsent(ym, k -> new int[2]);
                    if ("STOCK_IN".equals(txType) || "RETURN".equals(txType)) {
                        buckets[0] += qty;
                    } else if ("STOCK_OUT".equals(txType) || "ISSUE".equals(txType) || "DAMAGE".equals(txType)) {
                        buckets[1] += qty;
                    }
                }
            }
            int added = 0;
            for (Map.Entry<String, int[]> entry : monthlyTotals.entrySet()) {
                if (added >= 12) {
                    break;
                }
                m.getStockInMonthly().put(entry.getKey(), entry.getValue()[0]);
                m.getStockOutMonthly().put(entry.getKey(), entry.getValue()[1]);
                added++;
            }
        }
        return m;
    }

    public List<List<String>> runTabularQuery(String sql) throws SQLException {
        return runTabularQuery(sql, 0);
    }

    public List<List<String>> runTabularQuery(String sql, int maxRows) throws SQLException {
        List<List<String>> rows = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (maxRows > 0) {
                ps.setMaxRows(maxRows);
            }
            try (ResultSet rs = ps.executeQuery()) {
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
