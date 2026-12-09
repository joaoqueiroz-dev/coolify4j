package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Immutable acknowledgement, not a complete server or job completion result.
 *
 * @param message nonblank server-provided message
 */
public record DeleteServerResponse(String message) {
    /**
     * Validates the acknowledgement from the inspected controller.
     *
     * @param message nonblank message
     * @throws IllegalArgumentException if the acknowledgement is missing
     */
    public DeleteServerResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Server acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "DeleteServerResponse[content=redacted]";
    }
}
