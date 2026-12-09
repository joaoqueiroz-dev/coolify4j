package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Immutable deletion acknowledgement; effects are documented by the corresponding operation.
 *
 * @param message server message
 */
public record DeleteStorageBackupScheduleResponse(String message) {
    /**
     * Requires a nonblank acknowledgement.
     *
     * @param message nonblank message
     */
    public DeleteStorageBackupScheduleResponse {
        StorageValidation.requiredText(message);
    }

    @Override
    public String toString() {
        return "DeleteStorageBackupScheduleResponse[content=redacted]";
    }
}
