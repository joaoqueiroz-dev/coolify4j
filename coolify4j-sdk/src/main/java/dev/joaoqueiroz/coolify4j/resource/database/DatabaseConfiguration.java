package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Typed immutable creation options for one supported engine. Implementations are
 * closed so an engine cannot be paired with arbitrary keys from another engine.
 * This contract contains no HTTP or JSON implementation types.
 */
public sealed interface DatabaseConfiguration permits PostgresqlConfiguration, MysqlConfiguration,
        MariadbConfiguration, MongodbConfiguration, RedisConfiguration, KeydbConfiguration, DragonflyConfiguration,
        ClickhouseConfiguration {
    /**
     * {@return the engine selected by this configuration}
     */
    DatabaseEngine engine();
}
