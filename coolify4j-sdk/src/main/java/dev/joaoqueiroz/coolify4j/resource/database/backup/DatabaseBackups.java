package dev.joaoqueiroz.coolify4j.resource.database.backup;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseOperationResponse;

/**
 * Native database backup operations. PostgreSQL, MySQL, MariaDB, MongoDB and
 * ClickHouse support this workflow in the inspected API; Redis, KeyDB and
 * Dragonfly do not. The server checks engine support and resource access.
 * No preflight reads, automatic retries or polling are performed.
 */
public interface DatabaseBackups {
    /**
     * Lists schedules and included execution metadata. Requires read permission.
     *
     * @param databaseUuid nonblank database identifier without whitespace/controls/dot segments
     * @return immutable schedule list
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    List<DatabaseBackupSchedule> list(String databaseUuid);

    /**
     * Creates a schedule; frequency is required. Defaults for omitted settings
     * come from Coolify. backupNow=true additionally requires deploy permission
     * and queues execution after creation. New S3 destinations require credential-use access.
     *
     * @param databaseUuid database identifier
     * @param request      required settings with frequency
     * @return schedule creation acknowledgement, not a completed archive
     * @throws IllegalArgumentException if the identifier, request or creation settings are invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    CreateDatabaseBackupResponse create(String databaseUuid, DatabaseBackupRequest request);

    /**
     * Updates supplied schedule fields using PATCH. Requires write permission;
     * backupNow=true also requires deploy. Server defaults, nullable-field
     * normalization and existing schedule state determine final values.
     *
     * @param databaseUuid database identifier
     * @param scheduleUuid schedule identifier
     * @param request      required nonempty partial settings
     * @return acknowledgement, not completion of an optional immediate backup
     * @throws IllegalArgumentException if an identifier or request is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DatabaseOperationResponse update(String databaseUuid, String scheduleUuid, DatabaseBackupRequest request);

    /**
     * Queues an existing schedule through PATCH with only backup_now=true.
     * Requires write and deploy. No unsupported standalone run endpoint is invented.
     *
     * @param databaseUuid database identifier
     * @param scheduleUuid schedule identifier
     * @return update acknowledgement, not an execution UUID or completed archive
     * @throws IllegalArgumentException if an identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DatabaseOperationResponse run(String databaseUuid, String scheduleUuid);

    /**
     * Lists execution history without automatic pagination. Requires read.
     * Messages and filenames can contain sensitive remote text.
     *
     * @param databaseUuid database identifier
     * @param scheduleUuid schedule identifier
     * @return immutable execution envelope
     * @throws IllegalArgumentException if an identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DatabaseBackupExecutions executions(String databaseUuid, String scheduleUuid);

    /**
     * Deletes the schedule and execution records and attempts local archive
     * deletion when the server is functional. Local deletion cannot be disabled
     * through this endpoint; deleteS3 controls additional S3 deletion. Requires delete.
     *
     * @param databaseUuid database identifier
     * @param scheduleUuid schedule identifier
     * @param options      required S3 choice
     * @return acknowledgement; failures can leave partial remote deletion
     * @throws IllegalArgumentException if an identifier or options are invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DatabaseOperationResponse deleteScheduleAndArchives(String databaseUuid, String scheduleUuid,
                                                        DeleteDatabaseBackupOptions options);

    /**
     * Deletes one execution record and attempts its local archive deletion.
     * An unreachable server can leave local files behind; S3 deletion is explicit.
     *
     * @param databaseUuid  database identifier
     * @param scheduleUuid  schedule identifier
     * @param executionUuid execution identifier
     * @param options       required S3 choice
     * @return acknowledgement; this is not transactional across storage systems
     * @throws IllegalArgumentException if an identifier or options are invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DatabaseOperationResponse deleteExecutionAndArchive(String databaseUuid, String scheduleUuid,
                                                        String executionUuid, DeleteDatabaseBackupOptions options);
}
