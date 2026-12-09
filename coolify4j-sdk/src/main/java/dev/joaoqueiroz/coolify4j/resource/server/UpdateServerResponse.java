package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Immutable acknowledgement, not a complete server or job completion result.
 *
 * @param uuid nonblank server-provided uuid
 */
public record UpdateServerResponse(String uuid) {
    /**
     * Validates the acknowledgement from the inspected controller.
     *
     * @param uuid nonblank uuid
     * @throws IllegalArgumentException if the acknowledgement is missing
     */
    public UpdateServerResponse {
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Server acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "UpdateServerResponse[content=redacted]";
    }
}
