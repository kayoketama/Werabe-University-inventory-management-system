package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.StockTransactionDto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles stock transactions (Stock In & Stock Out) via the Spring Boot REST API.
 */
public class StockService {

    private final ApiClient apiClient;

    public StockService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<StockTransactionDto> getTransactions() throws ApiException {
        try {
            return apiClient.getList("/api/stock", StockTransactionDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                try {
                    return apiClient.getList("/api/stock/transactions", StockTransactionDto.class);
                } catch (ApiException ex2) {
                    if (ex2.getStatusCode() == 404 || ex2.getStatusCode() == 405) {
                        return apiClient.getList("/api/stock-transactions", StockTransactionDto.class);
                    }
                    throw ex2;
                }
            }
            throw ex;
        }
    }

    public StockTransactionDto recordStockIn(
            long itemId,
            int quantity,
            Long supplierId,
            String referenceNumber,
            String date,
            String notes
    ) throws ApiException {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("itemId", itemId);
        payload.put("quantity", quantity);
        if (supplierId != null) {
            payload.put("supplierId", supplierId);
        }
        payload.put("referenceNumber", referenceNumber);
        payload.put("date", date);
        payload.put("notes", notes);
        payload.put("type", "STOCK_IN");

        try {
            return apiClient.post("/api/stock/in", payload, StockTransactionDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404) {
                return apiClient.post("/api/stock-in", payload, StockTransactionDto.class);
            }
            throw ex;
        }
    }

    public StockTransactionDto recordStockOut(
            long itemId,
            int quantity,
            Long departmentId,
            String requestedBy,
            String purpose,
            String date,
            String notes
    ) throws ApiException {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("itemId", itemId);
        payload.put("quantity", quantity);
        if (departmentId != null) {
            payload.put("departmentId", departmentId);
        }
        payload.put("requestedBy", requestedBy);
        payload.put("purpose", purpose);
        payload.put("date", date);
        payload.put("notes", notes);
        payload.put("type", "STOCK_OUT");

        try {
            return apiClient.post("/api/stock/out", payload, StockTransactionDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404) {
                return apiClient.post("/api/stock-out", payload, StockTransactionDto.class);
            }
            throw ex;
        }
    }
}
