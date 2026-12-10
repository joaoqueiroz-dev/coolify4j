package dev.joaoqueiroz.coolify4j.resource.database;

import dev.joaoqueiroz.coolify4j.internal.database.DatabaseValidation;

/**
 * Creation acknowledgement; connection URLs are returned only when permitted.
 * This is not proof that an instant deployment completed.
 *
 * @param uuid          required created UUID
 * @param internalDbUrl optional sensitive internal connection URL
 * @param externalDbUrl optional sensitive external connection URL
 */
public record CreateDatabaseResponse(String uuid, String internalDbUrl, String externalDbUrl) {
    /**
     * Validates the controller's required creation acknowledgement.
     *
     * @param uuid          required created UUID
     * @param internalDbUrl nullable sensitive URL
     * @param externalDbUrl nullable sensitive URL
     */
    public CreateDatabaseResponse {
        DatabaseValidation.requiredText(uuid);
    }

    @Override
    public String toString() {
        return "CreateDatabaseResponse[content=redacted]";
    }
}
