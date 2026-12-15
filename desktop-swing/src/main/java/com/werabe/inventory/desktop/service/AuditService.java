package com.werabe.inventory.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.AuditLogDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fetches immutable audit trail logs from /api/audit-logs or /api/reports/audit-log.
 */
public class AuditService {

    private final ApiClient apiClient;

    public AuditService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<AuditLogDto> getAuditLogs() throws ApiException {
        try {
            return apiClient.getList("/api/audit-logs", AuditLogDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return fetchFromAuditReport();
            }
            throw ex;
        }
    }

    private List<AuditLogDto> fetchFromAuditReport() throws ApiException {
        JsonNode report = apiClient.getJson("/api/reports/audit-log");
        if (report == null || !report.has("rows") || !report.get("rows").isArray()) {
            return List.of();
        }

        int dateIdx = 0;
        int timeIdx = 1;
        int userIdx = 2;
        int actionIdx = 3;
        int recordIdx = -1;
        int descIdx = 4;

        JsonNode headers = report.get("headers");
        if (headers != null && headers.isArray() && !headers.isEmpty()) {
            dateIdx = -1;
            timeIdx = -1;
            userIdx = -1;
            actionIdx = -1;
            recordIdx = -1;
            descIdx = -1;
            for (int i = 0; i < headers.size(); i++) {
                String h = headers.get(i).asText("").trim().toLowerCase(Locale.ROOT);
                if (h.contains("date")) dateIdx = i;
                else if (h.contains("time")) timeIdx = i;
                else if (h.contains("user")) userIdx = i;
                else if (h.contains("action")) actionIdx = i;
                else if (h.contains("record") || h.contains("entity")) recordIdx = i;
                else if (h.contains("desc") || h.contains("detail")) descIdx = i;
            }
        }

        JsonNode rows = report.get("rows");
        List<AuditLogDto> logs = new ArrayList<>(rows.size());
        long rowNum = 1L;
        for (JsonNode row : rows) {
            if (!row.isArray()) {
                continue;
            }
            AuditLogDto dto = new AuditLogDto();
            dto.setId(rowNum++);
            dto.setDate(cell(row, dateIdx));
            dto.setTime(cell(row, timeIdx));
            dto.setUsername(cell(row, userIdx));
            dto.setAction(cell(row, actionIdx));
            dto.setRecord(cell(row, recordIdx));
            dto.setDescription(cell(row, descIdx));
            logs.add(dto);
        }
        return logs;
    }

    private static String cell(JsonNode row, int idx) {
        if (idx < 0 || idx >= row.size()) {
            return null;
        }
        JsonNode node = row.get(idx);
        return node == null || node.isNull() ? null : node.asText();
    }
}
