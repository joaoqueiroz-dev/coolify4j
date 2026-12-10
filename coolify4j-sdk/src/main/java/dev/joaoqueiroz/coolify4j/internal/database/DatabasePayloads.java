package dev.joaoqueiroz.coolify4j.internal.database;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.resource.database.ClickhouseConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.CreateDatabaseRequest;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.DragonflyConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.KeydbConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.MariadbConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.MongodbConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.MysqlConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.PostgresqlConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.RedisConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupRequest;

/**
 * Internal fixed-field payload mapping; no public map or endpoint registry is exposed.
 */
final class DatabasePayloads {
    private DatabasePayloads() {
    }

    static Map<String, Object> create(CreateDatabaseRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        put(body, "server_uuid", request.serverUuid());
        put(body, "project_uuid", request.projectUuid());
        put(body, "environment_uuid", request.environmentUuid());
        put(body, "environment_name", request.environmentName());
        put(body, "destination_uuid", request.destinationUuid());
        put(body, "name", request.name());
        put(body, "description", request.description());
        put(body, "image", request.image());
        put(body, "is_public", request.isPublic());
        put(body, "public_port", request.publicPort());
        put(body, "public_port_timeout", request.publicPortTimeout());
        put(body, "limits_memory", request.limitsMemory());
        put(body, "limits_memory_swap", request.limitsMemorySwap());
        put(body, "limits_memory_swappiness", request.limitsMemorySwappiness());
        put(body, "limits_memory_reservation", request.limitsMemoryReservation());
        put(body, "limits_cpus", request.limitsCpus());
        put(body, "limits_cpuset", request.limitsCpuset());
        put(body, "limits_cpu_shares", request.limitsCpuShares());
        put(body, "instant_deploy", request.instantDeploy());
        put(body, "tags", request.tags());
        DatabaseConfiguration configuration = request.configuration();
        if (configuration instanceof PostgresqlConfiguration value) {
            put(body, "postgres_user", value.user());
            put(body, "postgres_password", value.password());
            put(body, "postgres_db", value.database());
            put(body, "postgres_initdb_args", value.initdbArgs());
            put(body, "postgres_host_auth_method", value.hostAuthMethod());
            put(body, "postgres_conf", value.configurationBase64());
        } else if (configuration instanceof MysqlConfiguration value) {
            put(body, "mysql_root_password", value.rootPassword());
            put(body, "mysql_user", value.user());
            put(body, "mysql_password", value.password());
            put(body, "mysql_database", value.database());
            put(body, "mysql_conf", value.configurationBase64());
        } else if (configuration instanceof MariadbConfiguration value) {
            put(body, "mariadb_root_password", value.rootPassword());
            put(body, "mariadb_user", value.user());
            put(body, "mariadb_password", value.password());
            put(body, "mariadb_database", value.database());
            put(body, "mariadb_conf", value.configurationBase64());
        } else if (configuration instanceof MongodbConfiguration value) {
            put(body, "mongo_initdb_root_username", value.rootUsername());
            put(body, "mongo_initdb_root_password", value.rootPassword());
            put(body, "mongo_initdb_database", value.database());
            put(body, "mongo_conf", value.configurationBase64());
        } else if (configuration instanceof RedisConfiguration value) {
            put(body, "redis_password", value.password());
            put(body, "redis_conf", value.configurationBase64());
        } else if (configuration instanceof KeydbConfiguration value) {
            put(body, "keydb_password", value.password());
            put(body, "keydb_conf", value.configurationBase64());
        } else if (configuration instanceof DragonflyConfiguration value) {
            put(body, "dragonfly_password", value.password());
        } else if (configuration instanceof ClickhouseConfiguration value) {
            put(body, "clickhouse_admin_user", value.adminUser());
            put(body, "clickhouse_admin_password", value.adminPassword());
        } else {
            throw new IllegalArgumentException("Unsupported database engine configuration.");
        }
        return body;
    }

    static Map<String, Object> backup(DatabaseBackupRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        put(body, "frequency", request.frequency());
        put(body, "enabled", request.enabled());
        put(body, "save_s3", request.saveS3());
        put(body, "disable_local_backup", request.disableLocalBackup());
        put(body, "dump_all", request.dumpAll());
        put(body, "backup_now", request.backupNow());
        put(body, "s3_storage_uuids", request.s3StorageUuids());
        put(body, "database_backup_retention_amount_locally", request.databaseBackupRetentionAmountLocally());
        put(body, "database_backup_retention_days_locally", request.databaseBackupRetentionDaysLocally());
        put(body, "database_backup_retention_max_storage_locally", request.databaseBackupRetentionMaxStorageLocally());
        put(body, "database_backup_retention_amount_s3", request.databaseBackupRetentionAmountS3());
        put(body, "database_backup_retention_days_s3", request.databaseBackupRetentionDaysS3());
        put(body, "database_backup_retention_max_storage_s3", request.databaseBackupRetentionMaxStorageS3());
        put(body, "timeout", request.timeout());
        put(body, "missing_backup_notification_days", request.missingBackupNotificationDays());
        if (request.hasDatabasesToBackup()) {
            body.put("databases_to_backup", request.databasesToBackup());
        }
        if (request.hasS3StorageUuid()) {
            body.put("s3_storage_uuid", request.s3StorageUuid());
        }
        return body;
    }

    private static void put(Map<String, Object> body, String key, Object value) {
        if (value != null) {
            body.put(key, value);
        }
    }
}
