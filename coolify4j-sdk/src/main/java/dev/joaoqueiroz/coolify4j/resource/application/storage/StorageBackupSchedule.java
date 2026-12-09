package dev.joaoqueiroz.coolify4j.resource.application.storage;

import java.math.BigDecimal;
import java.util.List;

/**
 * Immutable schedule acknowledgement. Metadata remains nullable when omitted;
 * storage type is open to future server values. This is not backup completion.
 *
 * @param uuid                          schedule UUID
 * @param message                       acknowledgement
 * @param storageUuid                   storage UUID
 * @param storageType                   server type
 * @param frequency                     schedule expression
 * @param enabled                       server-reported enabled
 * @param saveS3                        server-reported saveS3
 * @param disableLocalBackup            server-reported disableLocalBackup
 * @param stopDuringBackup              server-reported stopDuringBackup
 * @param s3StorageUuid                 server-reported s3StorageUuid
 * @param s3StorageUuids                server-reported s3StorageUuids
 * @param retentionAmountLocally        server-reported retentionAmountLocally
 * @param retentionDaysLocally          server-reported retentionDaysLocally
 * @param retentionMaxStorageLocally    server-reported retentionMaxStorageLocally
 * @param retentionAmountS3             server-reported retentionAmountS3
 * @param retentionDaysS3               server-reported retentionDaysS3
 * @param retentionMaxStorageS3         server-reported retentionMaxStorageS3
 * @param timeout                       server-reported timeout
 * @param missingBackupNotificationDays server-reported missingBackupNotificationDays
 */
public record StorageBackupSchedule(String uuid, String message, String storageUuid, String storageType,
                                    String frequency,
                                    Boolean enabled,
                                    Boolean saveS3,
                                    Boolean disableLocalBackup,
                                    Boolean stopDuringBackup,
                                    String s3StorageUuid,
                                    List<String> s3StorageUuids,
                                    Integer retentionAmountLocally,
                                    Integer retentionDaysLocally,
                                    BigDecimal retentionMaxStorageLocally,
                                    Integer retentionAmountS3,
                                    Integer retentionDaysS3,
                                    BigDecimal retentionMaxStorageS3,
                                    Integer timeout,
                                    Integer missingBackupNotificationDays) {
    /**
     * Validates acknowledgement and snapshots optional S3 metadata.
     *
     * @param uuid                          required schedule UUID
     * @param message                       required acknowledgement
     * @param storageUuid                   required storage UUID
     * @param storageType                   server type
     * @param frequency                     required frequency
     * @param enabled                       server-reported enabled
     * @param saveS3                        server-reported saveS3
     * @param disableLocalBackup            server-reported disableLocalBackup
     * @param stopDuringBackup              server-reported stopDuringBackup
     * @param s3StorageUuid                 server-reported s3StorageUuid
     * @param s3StorageUuids                server-reported s3StorageUuids
     * @param retentionAmountLocally        server-reported retentionAmountLocally
     * @param retentionDaysLocally          server-reported retentionDaysLocally
     * @param retentionMaxStorageLocally    server-reported retentionMaxStorageLocally
     * @param retentionAmountS3             server-reported retentionAmountS3
     * @param retentionDaysS3               server-reported retentionDaysS3
     * @param retentionMaxStorageS3         server-reported retentionMaxStorageS3
     * @param timeout                       server-reported timeout
     * @param missingBackupNotificationDays server-reported missingBackupNotificationDays
     */
    public StorageBackupSchedule {
        StorageValidation.requiredText(uuid);
        StorageValidation.requiredText(message);
        StorageValidation.requiredText(storageUuid);
        StorageValidation.requiredText(frequency);
        if (s3StorageUuids != null) {
            s3StorageUuids = List.copyOf(s3StorageUuids);
        }
    }

    @Override
    public String toString() {
        return "StorageBackupSchedule[content=redacted]";
    }
}
