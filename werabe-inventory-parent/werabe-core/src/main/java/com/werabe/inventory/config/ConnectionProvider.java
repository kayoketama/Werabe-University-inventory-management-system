package com.werabe.inventory.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Supplies JDBC connections to the DAO layer.
 *
 * <p>This is framework-neutral and preserves the existing
 * {@link DatabaseConnection} behavior as the default.</p>
 */
@FunctionalInterface
public interface ConnectionProvider {

    Connection getConnection() throws SQLException;

    static ConnectionProvider defaultProvider() {
        return DatabaseConnection::getConnection;
    }
}
