package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Queued backup acknowledgement. UUID identifies the schedule, not a finished archive/execution.
 *
 * @param uuid    schedule UUID
 * @param message queued acknowledgement
 */
public record RunStorageBackupResponse(String uuid, String message) {
    /**
     * Validates acknowledgement.
     *
     * @param uuid    nonblank schedule UUID
     * @param message nonblank message
     */
    public RunStorageBackupResponse {
        StorageValidation.requiredText(uuid);
        StorageValidation.requiredText(message);
    }

    @Override
    public String toString() {
        return "RunStorageBackupResponse[content=redacted]";
    }
}
