package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.location.LocationRequest;
import com.werabe.inventory.api.dto.location.LocationResponse;
import com.werabe.inventory.api.service.LocationApiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationApiService locationApiService;

    public LocationController(LocationApiService locationApiService) {
        this.locationApiService = locationApiService;
    }

    @GetMapping
    public List<LocationResponse> getLocations() throws SQLException {
        return locationApiService.getLocations();
    }

    @GetMapping("/{id}")
    public LocationResponse getLocation(@PathVariable int id) throws SQLException {
        return locationApiService.getLocation(id);
    }

    @PostMapping
    public ResponseEntity<LocationResponse> createLocation(@RequestBody LocationRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationApiService.createLocation(request));
    }

    @PutMapping("/{id}")
    public LocationResponse updateLocation(@PathVariable int id,
                                           @RequestBody LocationRequest request) throws SQLException {
        return locationApiService.updateLocation(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLocation(@PathVariable int id) throws SQLException {
        locationApiService.deleteLocation(id);
        return ResponseEntity.noContent().build();
    }
}
