package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.location.LocationRequest;
import com.werabe.inventory.api.dto.location.LocationResponse;
import com.werabe.inventory.api.exception.BusinessConflictException;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.dao.LocationDAO;
import com.werabe.inventory.model.Location;
import com.werabe.inventory.service.ActorProvider;
import com.werabe.inventory.service.AuditService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over LocationDAO for campus storage location management.
 */
@Service
public class LocationApiService {

    private static final String DEFAULT_CAMPUS_ZONE = "Main Campus";

    private final LocationDAO locationDAO;
    private final ActorProvider actorProvider;
    private final AuditService auditService;

    public LocationApiService(LocationDAO locationDAO,
                              ActorProvider actorProvider,
                              AuditService auditService) {
        this.locationDAO = locationDAO;
        this.actorProvider = actorProvider;
        this.auditService = auditService;
    }

    public List<LocationResponse> getLocations() throws SQLException {
        return ApiDtoMapper.toLocationResponses(locationDAO.findAll());
    }

    public LocationResponse getLocation(int locationId) throws SQLException {
        ApiInputValidator.requirePositiveId(locationId, "locationId");
        return locationDAO.findById(locationId)
                .map(ApiDtoMapper::toLocationResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found"));
    }

    public LocationResponse createLocation(LocationRequest request) throws SQLException {
        requireManagePermission();
        Location location = toValidatedModel(request);
        if (locationDAO.existsByBuildingAndRoom(location.getBuildingName(), location.getRoomNumber(), null)) {
            throw new BusinessConflictException("A storage location with this building and room number already exists");
        }
        Location saved = locationDAO.insert(location);
        auditService.log("CREATE_LOCATION", "LOCATION", String.valueOf(saved.getLocationId()),
                "Added storage location: " + saved);
        return ApiDtoMapper.toLocationResponse(saved);
    }

    public LocationResponse updateLocation(int locationId, LocationRequest request) throws SQLException {
        requireManagePermission();
        ApiInputValidator.requirePositiveId(locationId, "locationId");
        if (locationDAO.findById(locationId).isEmpty()) {
            throw new ResourceNotFoundException("Location not found");
        }
        Location location = toValidatedModel(request);
        location.setLocationId(locationId);
        if (locationDAO.existsByBuildingAndRoom(location.getBuildingName(), location.getRoomNumber(), locationId)) {
            throw new BusinessConflictException("A storage location with this building and room number already exists");
        }
        locationDAO.update(location);
        auditService.log("UPDATE_LOCATION", "LOCATION", String.valueOf(locationId),
                "Updated storage location #" + locationId + ": " + location);
        return ApiDtoMapper.toLocationResponse(location);
    }

    public void deleteLocation(int locationId) throws SQLException {
        requireManagePermission();
        ApiInputValidator.requirePositiveId(locationId, "locationId");
        Location existing = locationDAO.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found"));
        locationDAO.delete(locationId);
        auditService.log("DELETE_LOCATION", "LOCATION", String.valueOf(locationId),
                "Deleted storage location #" + locationId + ": " + existing);
    }

    private void requireManagePermission() {
        if (!actorProvider.hasPermission("INVENTORY_WRITE") && !actorProvider.hasPermission("USER_ADMIN")) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private static Location toValidatedModel(LocationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        String buildingName = requireTrimmed(request.buildingName(), "buildingName", 100);
        String roomNumber = requireTrimmed(request.roomNumber(), "roomNumber", 50);
        String campusZone = optionalTrimmed(request.campusZone(), "campusZone", 80);
        String description = optionalTrimmed(request.description(), "description", 255);

        Location location = new Location();
        location.setBuildingName(buildingName);
        location.setRoomNumber(roomNumber);
        location.setCampusZone(campusZone != null ? campusZone : DEFAULT_CAMPUS_ZONE);
        location.setDescription(description);
        return location;
    }

    private static String requireTrimmed(String value, String fieldName, int maxLength) {
        String text = ApiInputValidator.requireText(value, fieldName);
        if (text.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " is too long");
        }
        return text;
    }

    private static String optionalTrimmed(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        if (text.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " is too long");
        }
        return text;
    }
}
