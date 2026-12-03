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
        try {
            return apiClient.put("/api/requests/" + id + "/approve", body, InventoryRequestDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return apiClient.patch("/api/requests/" + id + "/status", body, InventoryRequestDto.class);
            }
            throw ex;
        }
    }

    public InventoryRequestDto reject(long id, String remarks) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("remarks", remarks == null ? "" : remarks);
        body.put("status", "Rejected");
        try {
            return apiClient.put("/api/requests/" + id + "/reject", body, InventoryRequestDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return apiClient.patch("/api/requests/" + id + "/status", body, InventoryRequestDto.class);
            }
            throw ex;
        }
    }

    public InventoryRequestDto complete(long id) throws ApiException {
        Map<String, Object> body = Map.of("status", "Completed");
        try {
            return apiClient.put("/api/requests/" + id + "/complete", body, InventoryRequestDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return apiClient.patch("/api/requests/" + id + "/status", body, InventoryRequestDto.class);
            }
            throw ex;
        }
    }
}
