package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DamagedItemDto;
import com.werabe.inventory.desktop.model.EmployeeDto;
import com.werabe.inventory.desktop.model.IssuedItemDto;
import com.werabe.inventory.desktop.model.ReturnedItemDto;

import java.util.List;

/**
 * Handles asset custody lifecycle: Issued Items, Returned Items, Damaged Items, and Employees lookup.
 */
public class AssetLifecycleService {

    private final ApiClient apiClient;

    public AssetLifecycleService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<EmployeeDto> getEmployees() throws ApiException {
        return apiClient.getList("/api/employees", EmployeeDto.class);
    }

    public List<IssuedItemDto> getIssuedItems() throws ApiException {
        return apiClient.getList("/api/issued-items", IssuedItemDto.class);
    }

    public IssuedItemDto issueItem(IssuedItemDto dto) throws ApiException {
        return apiClient.post("/api/issued-items", dto, IssuedItemDto.class);
    }

    public List<ReturnedItemDto> getReturnedItems() throws ApiException {
        return apiClient.getList("/api/returned-items", ReturnedItemDto.class);
    }

    public ReturnedItemDto recordReturn(ReturnedItemDto dto) throws ApiException {
        return apiClient.post("/api/returned-items", dto, ReturnedItemDto.class);
    }

    public List<DamagedItemDto> getDamagedItems() throws ApiException {
        return apiClient.getList("/api/damaged-items", DamagedItemDto.class);
    }

    public DamagedItemDto reportDamage(DamagedItemDto dto) throws ApiException {
        return apiClient.post("/api/damaged-items", dto, DamagedItemDto.class);
    }
}
