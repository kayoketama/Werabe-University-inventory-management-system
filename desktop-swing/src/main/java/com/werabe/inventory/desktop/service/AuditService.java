package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.AuditLogDto;

import java.util.List;

/**
 * Fetches immutable audit trail logs from /api/audit-logs.
 */
public class AuditService {

    private final ApiClient apiClient;

    public AuditService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<AuditLogDto> getAuditLogs() throws ApiException {
        return apiClient.getList("/api/audit-logs", AuditLogDto.class);
    }
}
