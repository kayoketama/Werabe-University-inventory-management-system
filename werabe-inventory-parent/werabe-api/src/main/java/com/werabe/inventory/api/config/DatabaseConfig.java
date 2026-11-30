package com.werabe.inventory.api.config;

import com.werabe.inventory.config.ConnectionProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.Objects;

/**
 * Exposes the Spring-managed DataSource to framework-neutral core DAOs through
 * the {@link ConnectionProvider} interface.
 */
@Configuration
public class DatabaseConfig {

    /**
     * Verifies that a Spring DataSource is present and adapts it for core DAOs.
     * Core DAO instances can receive this bean when API services are added in a
     * later step.
     */
    @Bean
    public ConnectionProvider connectionProvider(DataSource dataSource) {
        Objects.requireNonNull(dataSource, "Spring DataSource is required");
        return new SpringConnectionProvider(dataSource);
    }
}
