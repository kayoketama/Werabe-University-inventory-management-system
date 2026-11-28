package com.werabe.inventory.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class AuditLog {
    private long logId;
    private Integer userId;
    private String username;
    private String action;
    private String entityType;
    private String entityId;
    private String description;
    private LocalDate actionDate;
    private LocalTime actionTime;

    public long getLogId() { return logId; }
    public void setLogId(long logId) { this.logId = logId; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getActionDate() { return actionDate; }
    public void setActionDate(LocalDate actionDate) { this.actionDate = actionDate; }
    public LocalTime getActionTime() { return actionTime; }
    public void setActionTime(LocalTime actionTime) { this.actionTime = actionTime; }
}
