package com.werabe.inventory.service;

import com.werabe.inventory.dao.AuditLogDAO;
import com.werabe.inventory.model.AuditLog;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class AuditService {

    private final AuditLogDAO auditLogDAO;
    private final ActorProvider actorProvider;

    public AuditService() {
        this(new AuditLogDAO(), ActorProvider.NO_ACTOR);
    }

    public AuditService(AuditLogDAO auditLogDAO, ActorProvider actorProvider) {
        this.auditLogDAO = auditLogDAO;
        this.actorProvider = actorProvider;
    }

    public void log(String action, String entityType, String entityId, String description) {
        try {
            AuditLog log = new AuditLog();
            log.setUserId(actorProvider.getCurrentUserId());
            log.setUsername(actorProvider.getCurrentUsername());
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
