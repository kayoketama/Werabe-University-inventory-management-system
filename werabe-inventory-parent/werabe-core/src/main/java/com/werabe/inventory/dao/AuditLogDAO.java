package com.werabe.inventory.dao;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.AuditLog;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDAO {
    private final ConnectionProvider connections;

    public AuditLogDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public AuditLogDAO(ConnectionProvider connections) {
        this.connections = connections;
    }


    public void insert(AuditLog log) throws SQLException {
        String sql = """
            INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, description, action_date, action_time)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (log.getUserId() != null) {
                ps.setInt(1, log.getUserId());
            } else {
                ps.setNull(1, java.sql.Types.INTEGER);
            }
            ps.setString(2, log.getUsername());
            ps.setString(3, log.getAction());
            ps.setString(4, log.getEntityType());
            ps.setString(5, log.getEntityId());
            ps.setString(6, log.getDescription());
            ps.setDate(7, Date.valueOf(log.getActionDate() != null ? log.getActionDate() : LocalDate.now()));
            ps.setTime(8, Time.valueOf(log.getActionTime() != null ? log.getActionTime() : LocalTime.now()));
            ps.executeUpdate();
        }
    }

    public List<AuditLog> findByDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM audit_logs WHERE 1=1");
        if (startDate != null) sql.append(" AND action_date >= ?");
        if (endDate != null) sql.append(" AND action_date <= ?");
        sql.append(" ORDER BY log_id DESC");

        List<AuditLog> logs = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setMaxRows(500);
            int idx = 1;
            if (startDate != null) ps.setDate(idx++, Date.valueOf(startDate));
            if (endDate != null) ps.setDate(idx, Date.valueOf(endDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog l = new AuditLog();
                    l.setLogId(rs.getLong("log_id"));
                    int uid = rs.getInt("user_id");
                    l.setUserId(rs.wasNull() ? null : uid);
                    l.setUsername(rs.getString("username"));
                    l.setAction(rs.getString("action"));
                    l.setEntityType(rs.getString("entity_type"));
                    l.setEntityId(rs.getString("entity_id"));
                    l.setDescription(rs.getString("description"));
                    l.setActionDate(rs.getDate("action_date").toLocalDate());
                    l.setActionTime(rs.getTime("action_time").toLocalTime());
                    logs.add(l);
                }
            }
        }
        return logs;
    }
}
