package dev.joaoqueiroz.coolify4j.resource.database.backup;

import dev.joaoqueiroz.coolify4j.internal.database.DatabaseValidation;

/**
 * Schedule creation acknowledgement, not a completed backup archive.
 *
 * @param uuid    required schedule UUID
 * @param message required acknowledgement
 */
public record CreateDatabaseBackupResponse(String uuid, String message) {
    /**
     * Validates the required controller acknowledgement.
     *
     * @param uuid    nonblank schedule UUID
     * @param message nonblank acknowledgement
     */
    public CreateDatabaseBackupResponse {
        DatabaseValidation.requiredText(uuid);
        DatabaseValidation.requiredText(message);
    }

    @Override
    public String toString() {
        return "CreateDatabaseBackupResponse[content=redacted]";
    }
}
