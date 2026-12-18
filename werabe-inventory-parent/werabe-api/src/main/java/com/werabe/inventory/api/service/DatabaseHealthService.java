package com.werabe.inventory.api.service;

import com.werabe.inventory.config.ConnectionProvider;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Minimal database connectivity probe. Supports both MySQL and Apache Derby
 * without exposing JDBC URLs, usernames, passwords, or driver errors.
 */
@Service
public class DatabaseHealthService {

    private final ConnectionProvider connectionProvider;

    public DatabaseHealthService(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public boolean isDatabaseUp() {
        try (Connection connection = connectionProvider.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(healthQueryFor(connection))) {
            return resultSet.next();
        } catch (SQLException ignored) {
            return false;
        }
    }

    private static String healthQueryFor(Connection connection) throws SQLException {
        String product = connection.getMetaData().getDatabaseProductName();
        if (product != null && product.toLowerCase().contains("derby")) {
            return "SELECT 1 FROM SYSIBM.SYSDUMMY1";
        }
        return "SELECT 1";
    }
}
