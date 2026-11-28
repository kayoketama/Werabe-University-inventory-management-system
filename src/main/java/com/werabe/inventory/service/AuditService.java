package com.werabe.inventory.service;

import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.dao.AuditLogDAO;
import com.werabe.inventory.model.AuditLog;
import com.werabe.inventory.model.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class AuditService {

    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public void log(String action, String entityType, String entityId, String description) {
        try {
            User current = SessionManager.getCurrentUser();
            AuditLog log = new AuditLog();
            log.setUserId(current != null ? current.getUserId() : null);
            log.setUsername(current != null ? current.getUsername() : "system");
            log.setAction(action);
            log.setEntityType(entityType);
            log.setEntityId(entityId);
            log.setDescription(description);
            log.setActionDate(LocalDate.now());
            log.setActionTime(LocalTime.now());
            auditLogDAO.insert(log);
        } catch (SQLException ignored) {
            // Audit failure must never crash primary transaction flow
        }
    }

    public List<AuditLog> getLogs(LocalDate startDate, LocalDate endDate) throws SQLException {
        return auditLogDAO.findByDateRange(startDate, endDate);
    }
}
