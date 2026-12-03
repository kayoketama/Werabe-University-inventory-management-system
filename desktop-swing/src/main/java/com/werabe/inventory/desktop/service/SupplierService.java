package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.SupplierDto;

import java.util.List;

public class SupplierService {

    private final ApiClient apiClient;

    public SupplierService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<SupplierDto> getAll() throws ApiException {
        return apiClient.getList("/api/suppliers", SupplierDto.class);
    }

    public SupplierDto create(SupplierDto supplier) throws ApiException {
        return apiClient.post("/api/suppliers", supplier, SupplierDto.class);
    }

    public SupplierDto update(long id, SupplierDto supplier) throws ApiException {
        return apiClient.put("/api/suppliers/" + id, supplier, SupplierDto.class);
    }

    public void delete(long id) throws ApiException {
        apiClient.delete("/api/suppliers/" + id);
    }
}
