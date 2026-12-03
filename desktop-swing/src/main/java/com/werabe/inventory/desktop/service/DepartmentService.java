package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DepartmentDto;

import java.util.List;

public class DepartmentService {

    private final ApiClient apiClient;

    public DepartmentService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<DepartmentDto> getAll() throws ApiException {
        return apiClient.getList("/api/departments", DepartmentDto.class);
    }

    public DepartmentDto create(DepartmentDto department) throws ApiException {
        return apiClient.post("/api/departments", department, DepartmentDto.class);
    }

    public DepartmentDto update(long id, DepartmentDto department) throws ApiException {
        return apiClient.put("/api/departments/" + id, department, DepartmentDto.class);
    }

    public void delete(long id) throws ApiException {
        apiClient.delete("/api/departments/" + id);
    }
}
