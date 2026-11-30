package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.InventoryRequest;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RequestDAO {
    private final ConnectionProvider connections;

    public RequestDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public RequestDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public List<InventoryRequest> findAll() throws SQLException {
        String sql = """
            SELECT r.*, u1.full_name AS requester_name, d.department_name,
                   ri.item_id, i.item_name, ri.quantity, u2.full_name AS approved_by_name
            FROM inventory_requests r
            JOIN users u1 ON r.requester_id = u1.user_id
            JOIN departments d ON r.department_id = d.department_id
            LEFT JOIN request_items ri ON r.request_id = ri.request_id
            LEFT JOIN items i ON ri.item_id = i.item_id
            LEFT JOIN users u2 ON r.approved_by = u2.user_id
            ORDER BY r.request_date DESC, r.request_id DESC
            """;
        List<InventoryRequest> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                InventoryRequest req = new InventoryRequest();
                req.setRequestId(rs.getInt("request_id"));
                req.setRequesterId(rs.getInt("requester_id"));
                req.setRequesterName(rs.getString("requester_name"));
                req.setDepartmentId(rs.getInt("department_id"));
                req.setDepartmentName(rs.getString("department_name"));
                req.setItemId(rs.getInt("item_id"));
                req.setItemName(rs.getString("item_name"));
                req.setQuantity(rs.getInt("quantity"));
                req.setPurpose(rs.getString("purpose"));
                req.setRequestDate(rs.getDate("request_date").toLocalDate());
                req.setApprovalStatus(rs.getString("approval_status"));
                int appBy = rs.getInt("approved_by");
                req.setApprovedBy(rs.wasNull() ? null : appBy);
                req.setApprovedByName(rs.getString("approved_by_name"));
                Date appDate = rs.getDate("approval_date");
                if (appDate != null) req.setApprovalDate(appDate.toLocalDate());
                req.setRemarks(rs.getString("remarks"));
                list.add(req);
            }
        }
        return list;
    }

    public int createRequest(InventoryRequest req) throws SQLException {
        String insertReq = """
            INSERT INTO inventory_requests (requester_id, department_id, purpose, request_date, approval_status, remarks)
            VALUES (?, ?, ?, ?, 'Pending', ?)
            """;
        String insertItem = "INSERT INTO request_items (request_id, item_id, quantity) VALUES (?, ?, ?)";

        Connection conn = null;
        try {
            conn = connections.getConnection();
            conn.setAutoCommit(false);

            int reqId;
            try (PreparedStatement ps = conn.prepareStatement(insertReq, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, req.getRequesterId());
                ps.setInt(2, req.getDepartmentId());
                ps.setString(3, req.getPurpose());
                ps.setDate(4, Date.valueOf(req.getRequestDate()));
                ps.setString(5, req.getRemarks());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Could not create request.");
                    reqId = keys.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertItem)) {
                ps.setInt(1, reqId);
                ps.setInt(2, req.getItemId());
                ps.setInt(3, req.getQuantity());
                ps.executeUpdate();
            }

            conn.commit();
            return reqId;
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

    public void updateApprovalStatus(int requestId, String status, int approverId, String remarks) throws SQLException {
        String sql = """
            UPDATE inventory_requests
            SET approval_status = ?, approved_by = ?, approval_date = ?, remarks = COALESCE(?, remarks)
            WHERE request_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, approverId);
            ps.setDate(3, Date.valueOf(LocalDate.now()));
            ps.setString(4, remarks);
            ps.setInt(5, requestId);
            ps.executeUpdate();
        }
    }
}
