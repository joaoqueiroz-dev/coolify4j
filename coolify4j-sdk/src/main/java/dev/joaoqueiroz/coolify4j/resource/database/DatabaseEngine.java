package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Engines supported for database creation. Response type strings remain open to future values.
 */
public enum DatabaseEngine {
    /**
     * POSTGRESQL creation.
     */
    POSTGRESQL("postgresql", true),
    /**
     * MYSQL creation.
     */
    MYSQL("mysql", true),
    /**
     * MARIADB creation.
     */
    MARIADB("mariadb", true),
    /**
     * MONGODB creation.
     */
    MONGODB("mongodb", true),
    /**
     * REDIS creation.
     */
    REDIS("redis", false),
    /**
     * KEYDB creation.
     */
    KEYDB("keydb", false),
    /**
     * DRAGONFLY creation.
     */
    DRAGONFLY("dragonfly", false),
    /**
     * CLICKHOUSE creation.
     */
    CLICKHOUSE("clickhouse", true);

    private final String apiValue;
    private final boolean scheduledBackups;

    DatabaseEngine(String apiValue, boolean scheduledBackups) {
        this.apiValue = apiValue;
        this.scheduledBackups = scheduledBackups;
    }

    /**
     * {@return the fixed creation endpoint segment}
     */
    public String apiValue() {
        return apiValue;
    }

    /**
     * Reports native backup scheduling in the inspected upstream revision.
     * This does not validate permissions, server health or a running installation.
     *
     * @return whether the engine has the native database backup workflow
     */
    public boolean supportsScheduledBackups() {
        return scheduledBackups;
    }
}
