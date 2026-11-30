package com.werabe.inventory.api.service;

import com.werabe.inventory.config.ConnectionProvider;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Minimal database connectivity probe. It deliberately returns only a boolean
 * result and never exposes JDBC URLs, usernames, passwords, or driver errors.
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
             ResultSet resultSet = statement.executeQuery("SELECT 1")) {
            return resultSet.next();
        } catch (SQLException ignored) {
            return false;
        }
    }
}
