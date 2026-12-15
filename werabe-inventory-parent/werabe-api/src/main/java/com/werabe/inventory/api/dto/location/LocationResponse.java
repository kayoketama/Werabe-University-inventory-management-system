package com.werabe.inventory.api.dto.location;

public record LocationResponse(
        int id,
        String buildingName,
        String roomNumber,
        String campusZone,
        String description
) {
}
