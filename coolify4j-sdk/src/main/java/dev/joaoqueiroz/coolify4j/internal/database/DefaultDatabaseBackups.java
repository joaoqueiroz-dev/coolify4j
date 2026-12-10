package dev.joaoqueiroz.coolify4j.internal.database;

import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseOperationResponse;
import dev.joaoqueiroz.coolify4j.resource.database.backup.CreateDatabaseBackupResponse;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupExecutions;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupRequest;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupSchedule;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackups;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DeleteDatabaseBackupOptions;

final class DefaultDatabaseBackups implements DatabaseBackups {
    private final ApiTransport transport;

    DefaultDatabaseBackups(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<DatabaseBackupSchedule> list(String databaseUuid) {
        DatabaseValidation.identifier(databaseUuid);
        return transport.getList(DatabaseBackupSchedule.class, "databases", databaseUuid, "backups");
    }

    @Override
    public CreateDatabaseBackupResponse create(String databaseUuid, DatabaseBackupRequest request) {
        DatabaseValidation.identifier(databaseUuid);
        requireRequest(request);
        DatabaseValidation.requiredText(request.frequency());
        if (Boolean.TRUE.equals(request.disableLocalBackup()) && !Boolean.TRUE.equals(request.saveS3())) {
            throw new IllegalArgumentException("Creating a schedule without local archives requires S3.");
        }
        return transport.postObject(CreateDatabaseBackupResponse.class, DatabasePayloads.backup(request), 201,
                "databases", databaseUuid, "backups");
    }

    @Override
    public DatabaseOperationResponse update(String databaseUuid, String scheduleUuid, DatabaseBackupRequest request) {
        DatabaseValidation.identifier(databaseUuid);
        DatabaseValidation.identifier(scheduleUuid);
        requireRequest(request);
        return transport.patchObject(DatabaseOperationResponse.class, DatabasePayloads.backup(request), 200,
                "databases", databaseUuid, "backups", scheduleUuid);
    }

    @Override
    public DatabaseOperationResponse run(String databaseUuid, String scheduleUuid) {
        return update(databaseUuid, scheduleUuid, DatabaseBackupRequest.builder().backupNow(true).build());
    }

    @Override
    public DatabaseBackupExecutions executions(String databaseUuid, String scheduleUuid) {
        DatabaseValidation.identifier(databaseUuid);
        DatabaseValidation.identifier(scheduleUuid);
        return transport.getObject(DatabaseBackupExecutions.class, "databases", databaseUuid,
                "backups", scheduleUuid, "executions");
    }

    @Override
    public DatabaseOperationResponse deleteScheduleAndArchives(String databaseUuid, String scheduleUuid,
                                                               DeleteDatabaseBackupOptions options) {
        DatabaseValidation.identifier(databaseUuid);
        DatabaseValidation.identifier(scheduleUuid);
        return transport.deleteObject(DatabaseOperationResponse.class, deletionQuery(options),
                "databases", databaseUuid, "backups", scheduleUuid);
    }

    @Override
    public DatabaseOperationResponse deleteExecutionAndArchive(String databaseUuid, String scheduleUuid,
                                                               String executionUuid,
                                                               DeleteDatabaseBackupOptions options) {
        DatabaseValidation.identifier(databaseUuid);
        DatabaseValidation.identifier(scheduleUuid);
        DatabaseValidation.identifier(executionUuid);
        return transport.deleteObject(DatabaseOperationResponse.class, deletionQuery(options),
                "databases", databaseUuid, "backups", scheduleUuid, "executions", executionUuid);
    }

    private static Map<String, String> deletionQuery(DeleteDatabaseBackupOptions options) {
        if (options == null) {
            throw new IllegalArgumentException("Backup archive deletion options are required.");
        }
        return Map.of("delete_s3", Boolean.toString(options.deleteS3()));
    }

    private static void requireRequest(DatabaseBackupRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Database backup request is required.");
        }
    }
}
