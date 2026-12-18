package com.werabe.inventory.config;

/**
 * Supported relational database engines for Werabe University Inventory Management System.
 */
public enum DatabaseType {
    MYSQL("mysql", "MySQL", "com.mysql.cj.jdbc.Driver"),
    DERBY_EMBEDDED("derby-embedded", "Apache Derby (Embedded)", "org.apache.derby.jdbc.EmbeddedDriver"),
    DERBY_NETWORK("derby-network", "Apache Derby (Network Server)", "org.apache.derby.jdbc.ClientDriver");

    private final String code;
    private final String displayName;
    private final String driverClassName;

    DatabaseType(String code, String displayName, String driverClassName) {
        this.code = code;
        this.displayName = displayName;
        this.driverClassName = driverClassName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDriverClassName() {
        return driverClassName;
    }

    public boolean isDerby() {
        return this == DERBY_EMBEDDED || this == DERBY_NETWORK;
    }

    public boolean isDerbyEmbedded() {
        return this == DERBY_EMBEDDED;
    }

    public boolean isDerbyNetwork() {
        return this == DERBY_NETWORK;
    }

    public boolean isMySql() {
        return this == MYSQL;
    }

    public String healthCheckQuery() {
        return isDerby() ? "SELECT 1 FROM SYSIBM.SYSDUMMY1" : "SELECT 1";
    }

    public static DatabaseType resolve(String dbTypeRaw, String derbyModeRaw) {
        String normalizedType = dbTypeRaw == null ? "" : dbTypeRaw.trim().toLowerCase();
        String normalizedMode = derbyModeRaw == null ? "" : derbyModeRaw.trim().toLowerCase();

        return switch (normalizedType) {
            case "", "mysql" -> MYSQL;
            case "derby", "javadb", "apache_derby", "apache-derby" ->
                    ("network".equals(normalizedMode) || "client".equals(normalizedMode) || "server".equals(normalizedMode))
                            ? DERBY_NETWORK
                            : DERBY_EMBEDDED;
            case "derby-embedded", "derby_embedded" -> DERBY_EMBEDDED;
            case "derby-network", "derby_network", "derby-client", "derby_client" -> DERBY_NETWORK;
            default -> throw new IllegalArgumentException(
                    "Unsupported DB_TYPE: '" + dbTypeRaw + "'. Expected 'mysql' or 'derby'."
            );
        };
    }

    public String toDbTypeValue() {
        return isDerby() ? "derby" : "mysql";
    }

    public String toDerbyModeValue() {
        return this == DERBY_NETWORK ? "network" : "embedded";
    }

    @Override
    public String toString() {
        return displayName;
    }
}
