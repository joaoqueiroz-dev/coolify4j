package dev.joaoqueiroz.coolify4j.resource.database;

import dev.joaoqueiroz.coolify4j.internal.database.DatabaseValidation;

/**
 * Server acknowledgement, not completion of asynchronous lifecycle or cleanup work.
 *
 * @param message required acknowledgement; explicit accessor can contain remote text
 */
public record DatabaseOperationResponse(String message) {
    /**
     * Validates the required acknowledgement.
     *
     * @param message nonblank server acknowledgement
     */
    public DatabaseOperationResponse {
        DatabaseValidation.requiredText(message);
    }

    @Override
    public String toString() {
        return "DatabaseOperationResponse[content=redacted]";
    }
}
