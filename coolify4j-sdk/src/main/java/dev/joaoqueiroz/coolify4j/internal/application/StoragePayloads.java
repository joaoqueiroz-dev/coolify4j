package dev.joaoqueiroz.coolify4j.internal.application;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageBackupScheduleRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageReference;

/**
 * Fixed storage selector and backup payload mapping; internal only.
 */
final class StoragePayloads {
    private StoragePayloads() {
    }

    static Map<String, Object> selector(String type, StorageReference reference) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type);
        if (reference.uuid() != null) {
            body.put("uuid", reference.uuid());
        } else {
            body.put("id", reference.id());
        }
        return body;
    }

    static Map<String, Object> schedule(StorageBackupScheduleRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("frequency", request.frequency());
        if (request.enabled() != null) {
            body.put("enabled", request.enabled());
        }
        if (request.saveS3() != null) {
            body.put("save_s3", request.saveS3());
        }
        if (request.disableLocalBackup() != null) {
            body.put("disable_local_backup", request.disableLocalBackup());
        }
        if (request.stopDuringBackup() != null) {
            body.put("stop_during_backup", request.stopDuringBackup());
        }
        if (request.s3StorageUuid() != null) {
            body.put("s3_storage_uuid", request.s3StorageUuid());
        }
        if (request.s3StorageUuids() != null) {
            body.put("s3_storage_uuids", request.s3StorageUuids());
        }
        if (request.retentionAmountLocally() != null) {
            body.put("retention_amount_locally", request.retentionAmountLocally());
        }
        if (request.retentionDaysLocally() != null) {
            body.put("retention_days_locally", request.retentionDaysLocally());
        }
        if (request.retentionMaxStorageLocally() != null) {
            body.put("retention_max_storage_locally", request.retentionMaxStorageLocally());
        }
        if (request.retentionAmountS3() != null) {
            body.put("retention_amount_s3", request.retentionAmountS3());
        }
        if (request.retentionDaysS3() != null) {
            body.put("retention_days_s3", request.retentionDaysS3());
        }
        if (request.retentionMaxStorageS3() != null) {
            body.put("retention_max_storage_s3", request.retentionMaxStorageS3());
        }
        if (request.timeout() != null) {
            body.put("timeout", request.timeout());
        }
        if (request.missingBackupNotificationDays() != null) {
            body.put("missing_backup_notification_days", request.missingBackupNotificationDays());
        }
        return body;
    }
}
