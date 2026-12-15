package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.DamagedItemDto;
import com.werabe.inventory.desktop.model.EmployeeDto;
import com.werabe.inventory.desktop.model.IssuedItemDto;
import com.werabe.inventory.desktop.model.ReturnedItemDto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        try {
            return apiClient.getList("/api/issues", IssuedItemDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return apiClient.getList("/api/issued-items", IssuedItemDto.class);
            }
            throw ex;
        }
    }

    public IssuedItemDto issueItem(IssuedItemDto dto) throws ApiException {
        try {
            return apiClient.post("/api/issues", dto, IssuedItemDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return apiClient.post("/api/issued-items", dto, IssuedItemDto.class);
            }
            throw ex;
        }
    }

    public List<ReturnedItemDto> getReturnedItems() throws ApiException {
        try {
            return apiClient.getList("/api/returns", ReturnedItemDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return apiClient.getList("/api/returned-items", ReturnedItemDto.class);
            }
            throw ex;
        }
    }

    public ReturnedItemDto recordReturn(ReturnedItemDto dto) throws ApiException {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (dto.getIssueId() != null) {
            payload.put("issueId", dto.getIssueId());
        }
        if (dto.getReturnedByEmployeeId() != null) {
            payload.put("returnedBy", dto.getReturnedByEmployeeId());
        }
        payload.put("returnDate", dto.getReturnDate());
        payload.put("conditionBeforeReturn", dto.getConditionBefore());
        payload.put("conditionAfterReturn", dto.getConditionAfter());
        payload.put("remarks", dto.getRemarks());

        try {
            return apiClient.post("/api/returns", payload, ReturnedItemDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                return apiClient.post("/api/returned-items", dto, ReturnedItemDto.class);
            }
            throw ex;
        }
    }

    public List<DamagedItemDto> getDamagedItems() throws ApiException {
        return apiClient.getList("/api/damaged-items", DamagedItemDto.class);
    }

    public DamagedItemDto reportDamage(DamagedItemDto dto) throws ApiException {
        return apiClient.post("/api/damaged-items", dto, DamagedItemDto.class);
    }
}
