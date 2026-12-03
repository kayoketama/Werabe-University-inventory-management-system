package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.CategoryDto;

import java.util.List;

public class CategoryService {

    private final ApiClient apiClient;

    public CategoryService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<CategoryDto> getAll() throws ApiException {
        return apiClient.getList("/api/categories", CategoryDto.class);
    }

    public CategoryDto create(CategoryDto category) throws ApiException {
        return apiClient.post("/api/categories", category, CategoryDto.class);
    }

    public CategoryDto update(long id, CategoryDto category) throws ApiException {
        return apiClient.put("/api/categories/" + id, category, CategoryDto.class);
    }

    public void delete(long id) throws ApiException {
        apiClient.delete("/api/categories/" + id);
    }
}
