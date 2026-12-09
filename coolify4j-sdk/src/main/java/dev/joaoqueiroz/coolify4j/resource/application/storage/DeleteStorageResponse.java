package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Immutable deletion acknowledgement; effects are documented by the corresponding operation.
 *
 * @param message server message
 */
public record DeleteStorageResponse(String message) {
    /**
     * Requires a nonblank acknowledgement.
     *
     * @param message nonblank message
     */
    public DeleteStorageResponse {
        StorageValidation.requiredText(message);
    }

    @Override
    public String toString() {
        return "DeleteStorageResponse[content=redacted]";
    }
}
