package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.InventoryRequestDto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Departmental inventory requisition lifecycle service backed by /api/requests.
 */
public class RequestService {

    private final ApiClient apiClient;

    public RequestService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<InventoryRequestDto> getAll() throws ApiException {
        return apiClient.getList("/api/requests", InventoryRequestDto.class);
    }

    public InventoryRequestDto submitRequest(InventoryRequestDto req) throws ApiException {
        return apiClient.post("/api/requests", req, InventoryRequestDto.class);
    }

    public InventoryRequestDto approve(long id, Integer approvedQty, String remarks) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        if (approvedQty != null) body.put("approvedQuantity", approvedQty);
        if (remarks != null && !remarks.isBlank()) body.put("remarks", remarks);
        body.put("status", "Approved");
        return executeAction("/api/requests/" + id + "/approve", "/api/requests/" + id + "/status", body);
    }

    public InventoryRequestDto reject(long id, String remarks) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("remarks", remarks == null ? "" : remarks);
        body.put("status", "Rejected");
        return executeAction("/api/requests/" + id + "/reject", "/api/requests/" + id + "/status", body);
    }

    public InventoryRequestDto complete(long id) throws ApiException {
        Map<String, Object> body = Map.of("status", "Completed");
        return executeAction("/api/requests/" + id + "/complete", "/api/requests/" + id + "/status", body);
    }

    private InventoryRequestDto executeAction(String actionPath, String patchPath, Map<String, Object> body)
            throws ApiException {
        try {
            return apiClient.post(actionPath, body, InventoryRequestDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                try {
                    return apiClient.put(actionPath, body, InventoryRequestDto.class);
                } catch (ApiException ex2) {
                    if (ex2.getStatusCode() == 404 || ex2.getStatusCode() == 405) {
                        return apiClient.patch(patchPath, body, InventoryRequestDto.class);
                    }
                    throw ex2;
                }
            }
            throw ex;
        }
    }
}
