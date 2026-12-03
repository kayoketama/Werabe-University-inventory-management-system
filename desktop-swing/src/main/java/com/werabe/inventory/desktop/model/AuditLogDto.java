package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

public class AuditLogDto {
    @JsonAlias({"logId"})
    private Long id;
    private String username;
    private String action;
    @JsonAlias({"entityType", "record"})
    private String record;
    private String entityId;
    private String description;
    @JsonAlias({"actionDate", "createdAt"})
    private String date;
    @JsonAlias({"actionTime"})
    private String time;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getRecord() { return record; }
    public void setRecord(String record) { this.record = record; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
}
