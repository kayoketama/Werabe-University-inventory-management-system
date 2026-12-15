package com.werabe.inventory.dao;

import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.model.Location;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LocationDAO {
    private final ConnectionProvider connections;

    public LocationDAO() {
        this(ConnectionProvider.defaultProvider());
    }

    public LocationDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    public List<Location> findAll() throws SQLException {
        String sql = """
            SELECT location_id, building_name, room_number, campus_zone, description
            FROM locations
            ORDER BY building_name ASC, room_number ASC
            """;
        List<Location> list = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<Location> findById(int locationId) throws SQLException {
        String sql = """
            SELECT location_id, building_name, room_number, campus_zone, description
            FROM locations
            WHERE location_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, locationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public boolean existsByBuildingAndRoom(String buildingName, String roomNumber, Integer excludeLocationId)
            throws SQLException {
        String sql = excludeLocationId == null
                ? "SELECT 1 FROM locations WHERE LOWER(building_name) = LOWER(?) AND LOWER(room_number) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM locations WHERE LOWER(building_name) = LOWER(?) AND LOWER(room_number) = LOWER(?) AND location_id <> ? LIMIT 1";
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, buildingName);
            ps.setString(2, roomNumber);
            if (excludeLocationId != null) {
                ps.setInt(3, excludeLocationId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Location insert(Location location) throws SQLException {
        String sql = """
            INSERT INTO locations (building_name, room_number, campus_zone, description)
            VALUES (?, ?, ?, ?)
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, location.getBuildingName());
            ps.setString(2, location.getRoomNumber());
            ps.setString(3, location.getCampusZone());
            ps.setString(4, location.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    location.setLocationId(keys.getInt(1));
                }
            }
        }
        return location;
    }

    public boolean update(Location location) throws SQLException {
        String sql = """
            UPDATE locations
            SET building_name = ?, room_number = ?, campus_zone = ?, description = ?
            WHERE location_id = ?
            """;
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, location.getBuildingName());
            ps.setString(2, location.getRoomNumber());
            ps.setString(3, location.getCampusZone());
            ps.setString(4, location.getDescription());
            ps.setInt(5, location.getLocationId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int locationId) throws SQLException {
        String sql = "DELETE FROM locations WHERE location_id = ?";
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, locationId);
            return ps.executeUpdate() > 0;
        }
    }

    private static Location mapRow(ResultSet rs) throws SQLException {
        Location location = new Location();
        location.setLocationId(rs.getInt("location_id"));
        location.setBuildingName(rs.getString("building_name"));
        location.setRoomNumber(rs.getString("room_number"));
        location.setCampusZone(rs.getString("campus_zone"));
        location.setDescription(rs.getString("description"));
        return location;
    }
}
