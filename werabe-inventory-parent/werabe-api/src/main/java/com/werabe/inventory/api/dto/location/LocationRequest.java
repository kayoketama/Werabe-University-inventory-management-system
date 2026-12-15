package com.werabe.inventory.api.dto.location;

public record LocationRequest(
        String buildingName,
        String roomNumber,
        String campusZone,
        String description
) {
}
