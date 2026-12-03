package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DashboardSummary;

/**
 * Fetches live dashboard KPIs and chart breakdowns from the Spring Boot REST API.
 */
public class DashboardService {

    private final ApiClient apiClient;

    public DashboardService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public DashboardSummary getSummary() throws ApiException {
        try {
            return apiClient.get("/api/dashboard", DashboardSummary.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404) {
                return apiClient.get("/api/dashboard/summary", DashboardSummary.class);
            }
            throw ex;
        }
    }
}
