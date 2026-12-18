package com.werabe.inventory.api.config;

import com.werabe.inventory.config.ConnectionProvider;
import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseInitializer;
import com.werabe.inventory.config.DatabaseSettings;
import com.werabe.inventory.config.DatabaseType;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Objects;

/**
 * Configures the Spring-managed DataSource and exposes it to framework-neutral
 * core DAOs through {@link ConnectionProvider}.
 *
 * <p>MySQL remains the default primary production database. Apache Derby
 * (Embedded or Network Server) can be selected optionally for local development
 * and learning via {@code --spring.profiles.active=derby} or {@code DB_TYPE=derby}.</p>
 */
@Configuration
public class DatabaseConfig {

    @Bean
    public DatabaseSettings databaseSettings(Environment env) {
        boolean derbyProfileActive = Arrays.stream(env.getActiveProfiles())
                .anyMatch(p -> "derby".equalsIgnoreCase(p));

        String rawDbType = env.getProperty("werabe.db.type", derbyProfileActive ? "derby" : "mysql");
        if (derbyProfileActive && (rawDbType == null || rawDbType.isBlank() || "mysql".equalsIgnoreCase(rawDbType))) {
            rawDbType = "derby";
        }
        String derbyMode = env.getProperty("werabe.derby.mode", "embedded");
        DatabaseType type = DatabaseType.resolve(rawDbType, derbyMode);

        if (type.isDerby()) {
            String database = env.getProperty("werabe.derby.database", DatabaseSettings.DEFAULT_DERBY_DATABASE);
            String host = env.getProperty("werabe.derby.host", DatabaseSettings.DEFAULT_DERBY_HOST);
            int port = env.getProperty("werabe.derby.port", Integer.class, DatabaseSettings.DEFAULT_DERBY_PORT);
            String user = env.getProperty("werabe.derby.user", "");
            String password = env.getProperty("werabe.derby.password", "");
            boolean autoInit = env.getProperty("werabe.derby.auto-init", Boolean.class, true);
            return type.isDerbyNetwork()
                    ? DatabaseSettings.forDerbyNetwork(host, port, database, user, password, autoInit)
                    : DatabaseSettings.forDerbyEmbedded(
                            DatabaseSettings.resolveConsistentDerbyPath(database), user, password, autoInit);
        }

        // Primary production MySQL contract: fail fast if required settings are missing.
        String mysqlUrl = env.getProperty("spring.datasource.url", "");
        String mysqlUser = env.getProperty("spring.datasource.username", "");
        String mysqlPassword = env.getProperty("spring.datasource.password", "");
        if (mysqlUrl.isBlank()) {
            throw new IllegalStateException(
                    "WERABE_DB_URL is required when running with MySQL (DB_TYPE=mysql). "
                            + "For optional local Derby development, set DB_TYPE=derby or --spring.profiles.active=derby."
            );
        }
        return DatabaseSettings.forMySql(mysqlUrl, mysqlUser, mysqlPassword);
    }

    @Bean
    @Primary
    public DataSource dataSource(DatabaseSettings settings, Environment env) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(env.getProperty("spring.datasource.hikari.pool-name", "werabe-api-pool"));
        config.setJdbcUrl(settings.getJdbcUrl());
        config.setDriverClassName(settings.getDriverClassName());
        if (!settings.getUsername().isBlank()) {
            config.setUsername(settings.getUsername());
        }
        if (settings.getPassword() != null && !settings.getPassword().isEmpty()) {
            config.setPassword(settings.getPassword());
        }
        config.setConnectionTestQuery(settings.getHealthCheckQuery());
        config.setMaximumPoolSize(env.getProperty(
                "spring.datasource.hikari.maximum-pool-size",
                Integer.class,
                settings.getType().isDerby() ? 5 : 10));
        config.setMinimumIdle(env.getProperty(
                "spring.datasource.hikari.minimum-idle",
                Integer.class,
                settings.getType().isDerby() ? 1 : 2));
        config.setConnectionTimeout(env.getProperty(
                "spring.datasource.hikari.connection-timeout",
                Long.class,
                30000L));
        return new HikariDataSource(config);
    }

    @Bean
    public ConnectionProvider connectionProvider(DataSource dataSource, DatabaseSettings settings) throws SQLException {
        Objects.requireNonNull(dataSource, "Spring DataSource is required");
        ConnectionProvider provider = new SpringConnectionProvider(dataSource);
        if (settings.getType().isDerby() && settings.isAutoInitialize()) {
            DatabaseInitializer.ensureInitialized(provider);
        }
        return provider;
    }

    @Bean
    public DisposableBean derbyShutdownHook(DataSource dataSource, DatabaseSettings settings) {
        return () -> {
            if (dataSource instanceof HikariDataSource hikari && !hikari.isClosed()) {
                hikari.close();
            }
            if (settings.getType().isDerbyEmbedded()) {
                DatabaseConnection.shutdownDerby(settings);
            }
        };
    }
}
