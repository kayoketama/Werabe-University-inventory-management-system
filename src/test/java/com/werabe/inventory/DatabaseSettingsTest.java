package com.werabe.inventory;

import com.werabe.inventory.config.DatabaseSettings;
import com.werabe.inventory.config.DatabaseType;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSettingsTest {

    @Test
    void testMySqlRemainsDefaultWhenUnset() {
        DatabaseSettings settings = DatabaseSettings.fromPropertiesAndEnv(new Properties());
        assertEquals(DatabaseType.MYSQL, settings.getType());
        assertTrue(settings.getType().isMySql());
        assertFalse(settings.getType().isDerby());
        assertEquals("com.mysql.cj.jdbc.Driver", settings.getDriverClassName());
        assertEquals("SELECT 1", settings.getHealthCheckQuery());
    }

    @Test
    void testDerbyEmbeddedAndNetworkResolution() {
        DatabaseSettings embedded = DatabaseSettings.forDerbyEmbedded("werabe_inventory", "", "", true);
        assertEquals(DatabaseType.DERBY_EMBEDDED, embedded.getType());
        assertEquals("jdbc:derby:werabe_inventory;create=true", embedded.getJdbcUrl());
        assertEquals("jdbc:derby:werabe_inventory;shutdown=true", embedded.getDerbyShutdownUrl());
        assertEquals("org.apache.derby.jdbc.EmbeddedDriver", embedded.getDriverClassName());

        DatabaseSettings network = DatabaseSettings.forDerbyNetwork("localhost", 1527, "werabe_inventory", "app", "", true);
        assertEquals(DatabaseType.DERBY_NETWORK, network.getType());
        assertEquals("jdbc:derby://localhost:1527/werabe_inventory;create=true", network.getJdbcUrl());
        assertEquals("org.apache.derby.jdbc.ClientDriver", network.getDriverClassName());
    }

    @Test
    void testRejectsUnsafeDerbyDatabasePathAndInvalidPort() {
        assertThrows(IllegalArgumentException.class,
                () -> DatabaseSettings.forDerbyEmbedded("werabe;shutdown=true", "", "", true));
        assertThrows(IllegalArgumentException.class,
                () -> DatabaseSettings.forDerbyNetwork("localhost", 99999, "werabe_inventory", "", "", true));
    }
}
