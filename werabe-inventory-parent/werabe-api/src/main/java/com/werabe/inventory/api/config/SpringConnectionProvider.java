package com.werabe.inventory.api.config;

import com.werabe.inventory.config.ConnectionProvider;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Bridges the framework-neutral core {@link ConnectionProvider} contract to
 * the Spring-managed {@link DataSource}.
 *
 * <p>No DriverManager connection system is created here.</p>
 */
public class SpringConnectionProvider implements ConnectionProvider {

    private final DataSource dataSource;

    public SpringConnectionProvider(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}
