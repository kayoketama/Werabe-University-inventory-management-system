package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

public class LocationDto {
    @JsonAlias({"locationId"})
    private Long id;
    private String buildingName;
    private String roomNumber;
    private String campusZone;
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public String getCampusZone() { return campusZone; }
    public void setCampusZone(String campusZone) { this.campusZone = campusZone; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return (buildingName != null ? buildingName : "") +
                (roomNumber != null && !roomNumber.isBlank() ? " - " + roomNumber : "");
    }
}
