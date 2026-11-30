package com.werabe.inventory.service;

import com.werabe.inventory.dao.ReportDAO;
import com.werabe.inventory.model.DashboardMetrics;

import java.sql.SQLException;
import java.util.List;

public class ReportService {

    private final ReportDAO reportDAO;

    public ReportService() {
        this(new ReportDAO());
    }

    public ReportService(ReportDAO reportDAO) {
        this.reportDAO = reportDAO;
    }

    public DashboardMetrics getDashboardMetrics() throws SQLException {
        return reportDAO.loadDashboardMetrics();
    }

    public ReportData generateReport(String reportType) throws SQLException {
        return switch (reportType) {
            case "Complete Inventory Report" -> new ReportData(
                    List.of("Code", "Item Name", "Category", "Department", "Qty", "Unit Price", "Total Value", "Status"),
                    reportDAO.runTabularQuery("""
                        SELECT i.item_code, i.item_name, c.category_name, d.department_name,
                               i.quantity, i.unit_price, i.total_value, i.status
                        FROM items i
                        JOIN categories c ON i.category_id = c.category_id
                        JOIN departments d ON i.department_id = d.department_id
                        ORDER BY i.item_code
                        """)
            );
            case "Inventory by Department", "Department Inventory Report" -> new ReportData(
                    List.of("Department", "Code", "Total Items", "Total Units", "Total Value (ETB)"),
                    reportDAO.runTabularQuery("""
                        SELECT d.department_name, d.department_code, COUNT(i.item_id),
                               COALESCE(SUM(i.quantity),0), COALESCE(SUM(i.total_value),0)
                        FROM departments d LEFT JOIN items i ON d.department_id = i.department_id
                        GROUP BY d.department_id, d.department_name, d.department_code
                        """)
            );
            case "Inventory by Category" -> new ReportData(
                    List.of("Category", "Item Count", "Total Units", "Total Valuation (ETB)"),
                    reportDAO.runTabularQuery("""
                        SELECT c.category_name, COUNT(i.item_id),
                               COALESCE(SUM(i.quantity),0), COALESCE(SUM(i.total_value),0)
                        FROM categories c LEFT JOIN items i ON c.category_id = i.category_id
                        GROUP BY c.category_id, c.category_name
                        """)
            );
            case "Low Stock Report" -> new ReportData(
                    List.of("Code", "Item Name", "Department", "Current Qty", "Min Level", "Status"),
                    reportDAO.runTabularQuery("""
                        SELECT i.item_code, i.item_name, d.department_name, i.quantity, i.min_stock_level, i.status
                        FROM items i JOIN departments d ON i.department_id = d.department_id
                        WHERE i.quantity <= i.min_stock_level ORDER BY i.quantity ASC
                        """)
            );
            case "Out of Stock Report" -> new ReportData(
                    List.of("Code", "Item Name", "Category", "Department", "Last Updated"),
                    reportDAO.runTabularQuery("""
                        SELECT i.item_code, i.item_name, c.category_name, d.department_name, i.last_updated
                        FROM items i
                        JOIN categories c ON i.category_id = c.category_id
                        JOIN departments d ON i.department_id = d.department_id
                        WHERE i.quantity = 0
                        """)
            );
            case "Stock In Report" -> new ReportData(
                    List.of("Date", "Item", "Qty", "Reference", "Received By", "Notes"),
                    reportDAO.runTabularQuery("""
                        SELECT si.stock_in_date, i.item_name, si.quantity, si.reference_number, si.received_by, si.notes
                        FROM stock_in si JOIN items i ON si.item_id = i.item_id ORDER BY si.stock_in_date DESC
                        """)
            );
            case "Stock Out Report" -> new ReportData(
                    List.of("Date", "Item", "Department", "Qty", "Requested By", "Purpose"),
                    reportDAO.runTabularQuery("""
                        SELECT so.stock_out_date, i.item_name, d.department_name, so.quantity, so.requested_by, so.purpose
                        FROM stock_out so
                        JOIN items i ON so.item_id = i.item_id
                        JOIN departments d ON so.department_id = d.department_id
                        ORDER BY so.stock_out_date DESC
                        """)
            );
            case "Purchase Report", "Supplier Purchase Report" -> new ReportData(
                    List.of("Invoice", "Date", "Supplier", "Total Amount (ETB)", "Payment Status"),
                    reportDAO.runTabularQuery("""
                        SELECT p.invoice_number, p.purchase_date, s.company_name, p.total_amount, p.payment_status
                        FROM purchases p JOIN suppliers s ON p.supplier_id = s.supplier_id ORDER BY p.purchase_date DESC
                        """)
            );
            case "Issued Items Report" -> new ReportData(
                    List.of("Issue ID", "Item", "Employee", "Department", "Qty", "Issue Date", "Due Date", "Status"),
                    reportDAO.runTabularQuery("""
                        SELECT ii.issue_id, i.item_name, e.full_name, d.department_name, ii.quantity,
                               ii.issue_date, ii.expected_return_date, ii.status
                        FROM issued_items ii
                        JOIN items i ON ii.item_id = i.item_id
                        JOIN employees e ON ii.employee_id = e.employee_id
                        JOIN departments d ON ii.department_id = d.department_id
                        ORDER BY ii.issue_date DESC
                        """)
            );
            case "Returned Items Report" -> new ReportData(
                    List.of("Return ID", "Item", "Returned By", "Return Date", "Before", "After", "Remarks"),
                    reportDAO.runTabularQuery("""
                        SELECT ri.return_id, i.item_name, e.full_name, ri.return_date,
                               ri.condition_before, ri.condition_after, ri.remarks
                        FROM returned_items ri
                        JOIN items i ON ri.item_id = i.item_id
                        JOIN employees e ON ri.returned_by = e.employee_id
                        ORDER BY ri.return_date DESC
                        """)
            );
            case "Damaged Items Report" -> new ReportData(
                    List.of("Damage ID", "Item", "Qty", "Type", "Date", "Estimated Loss (ETB)", "Action Taken"),
                    reportDAO.runTabularQuery("""
                        SELECT d.damage_id, i.item_name, d.quantity, d.damage_type,
                               d.damage_date, d.estimated_loss, d.action_taken
                        FROM damaged_items d JOIN items i ON d.item_id = i.item_id ORDER BY d.damage_date DESC
                        """)
            );
            case "Inventory Valuation Report" -> new ReportData(
                    List.of("Code", "Item Name", "Qty", "Unit Price (ETB)", "Total Valuation (ETB)"),
                    reportDAO.runTabularQuery("""
                        SELECT item_code, item_name, quantity, unit_price, total_value
                        FROM items ORDER BY total_value DESC
                        """)
            );
            default -> new ReportData(
                    List.of("Date", "Time", "User", "Action", "Description"),
                    reportDAO.runTabularQuery("""
                        SELECT action_date, action_time, username, action, description
                        FROM audit_logs ORDER BY log_id DESC LIMIT 200
                        """)
            );
        };
    }

    public record ReportData(List<String> headers, List<List<String>> rows) {}
}
