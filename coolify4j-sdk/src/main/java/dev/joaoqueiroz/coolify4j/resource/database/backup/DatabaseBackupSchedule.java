package dev.joaoqueiroz.coolify4j.resource.database.backup;

import java.math.BigDecimal;
import java.util.List;

import dev.joaoqueiroz.coolify4j.internal.database.DatabaseValidation;

/**
 * Immutable backup schedule metadata; unknown fields and S3 credentials are ignored.
 * Nullable fields preserve missing data. Execution metadata may contain remote text.
 *
 * @param uuid                                     nullable server-reported uuid
 * @param frequency                                nullable server-reported frequency
 * @param enabled                                  nullable server-reported enabled
 * @param saveS3                                   nullable server-reported saveS3
 * @param disableLocalBackup                       nullable server-reported disableLocalBackup
 * @param dumpAll                                  nullable server-reported dumpAll
 * @param databasesToBackup                        nullable server-reported databasesToBackup
 * @param s3StorageUuid                            nullable server-reported s3StorageUuid
 * @param s3StorageUuids                           nullable server-reported s3StorageUuids
 * @param databaseBackupRetentionAmountLocally     nullable server-reported databaseBackupRetentionAmountLocally
 * @param databaseBackupRetentionDaysLocally       nullable server-reported databaseBackupRetentionDaysLocally
 * @param databaseBackupRetentionMaxStorageLocally nullable server-reported databaseBackupRetentionMaxStorageLocally
 * @param databaseBackupRetentionAmountS3          nullable server-reported databaseBackupRetentionAmountS3
 * @param databaseBackupRetentionDaysS3            nullable server-reported databaseBackupRetentionDaysS3
 * @param databaseBackupRetentionMaxStorageS3      nullable server-reported databaseBackupRetentionMaxStorageS3
 * @param timeout                                  nullable server-reported timeout
 * @param missingBackupNotificationDays            nullable server-reported missingBackupNotificationDays
 * @param lastExecutionAt                          nullable server-reported lastExecutionAt
 * @param executions                               nullable server-reported executions
 */
public record DatabaseBackupSchedule(String uuid, String frequency, Boolean enabled, Boolean saveS3,
                                     Boolean disableLocalBackup, Boolean dumpAll, String databasesToBackup,
                                     String s3StorageUuid, List<String> s3StorageUuids,
                                     Integer databaseBackupRetentionAmountLocally,
                                     Integer databaseBackupRetentionDaysLocally,
                                     BigDecimal databaseBackupRetentionMaxStorageLocally,
                                     Integer databaseBackupRetentionAmountS3, Integer databaseBackupRetentionDaysS3,
                                     BigDecimal databaseBackupRetentionMaxStorageS3, Integer timeout,
                                     Integer missingBackupNotificationDays, String lastExecutionAt,
                                     List<DatabaseBackupExecution> executions) {
    /**
     * Snapshots nested arrays without inventing omitted metadata.
     *
     * @param uuid                                     nullable server-reported uuid
     * @param frequency                                nullable server-reported frequency
     * @param enabled                                  nullable server-reported enabled
     * @param saveS3                                   nullable server-reported saveS3
     * @param disableLocalBackup                       nullable server-reported disableLocalBackup
     * @param dumpAll                                  nullable server-reported dumpAll
     * @param databasesToBackup                        nullable server-reported databasesToBackup
     * @param s3StorageUuid                            nullable server-reported s3StorageUuid
     * @param s3StorageUuids                           nullable server-reported s3StorageUuids
     * @param databaseBackupRetentionAmountLocally     nullable server-reported databaseBackupRetentionAmountLocally
     * @param databaseBackupRetentionDaysLocally       nullable server-reported databaseBackupRetentionDaysLocally
     * @param databaseBackupRetentionMaxStorageLocally nullable server-reported databaseBackupRetentionMaxStorageLocally
     * @param databaseBackupRetentionAmountS3          nullable server-reported databaseBackupRetentionAmountS3
     * @param databaseBackupRetentionDaysS3            nullable server-reported databaseBackupRetentionDaysS3
     * @param databaseBackupRetentionMaxStorageS3      nullable server-reported databaseBackupRetentionMaxStorageS3
     * @param timeout                                  nullable server-reported timeout
     * @param missingBackupNotificationDays            nullable server-reported missingBackupNotificationDays
     * @param lastExecutionAt                          nullable server-reported lastExecutionAt
     * @param executions                               nullable server-reported executions
     */
    public DatabaseBackupSchedule {
        s3StorageUuids = DatabaseValidation.snapshot(s3StorageUuids);
        if (executions != null) {
            if (executions.stream().anyMatch(value -> value == null)) {
                throw new IllegalArgumentException("Backup executions cannot contain null entries.");
            }
            executions = List.copyOf(executions);
        }
    }

    @Override
    public String toString() {
        return "DatabaseBackupSchedule[content=redacted]";
    }
}
