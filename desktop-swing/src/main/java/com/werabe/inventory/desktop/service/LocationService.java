package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.LocationDto;

import java.util.List;

public class LocationService {

    private final ApiClient apiClient;

    public LocationService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<LocationDto> getAll() throws ApiException {
        return apiClient.getList("/api/locations", LocationDto.class);
    }

    public LocationDto create(LocationDto location) throws ApiException {
        return apiClient.post("/api/locations", location, LocationDto.class);
    }

    public LocationDto update(long id, LocationDto location) throws ApiException {
        return apiClient.put("/api/locations/" + id, location, LocationDto.class);
    }

    public void delete(long id) throws ApiException {
        apiClient.delete("/api/locations/" + id);
    }
}
