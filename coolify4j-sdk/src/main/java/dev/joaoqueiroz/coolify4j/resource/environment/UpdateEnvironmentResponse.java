package dev.joaoqueiroz.coolify4j.resource.environment;

/**
 * Immutable acknowledgement returned by the environment operation.
 *
 * @param uuid        server-provided uuid
 * @param name        server-provided name
 * @param description server-provided description
 */
public record UpdateEnvironmentResponse(String uuid, String name, String description) {
    /**
     * Validates the acknowledgement field supplied by the inspected controller.
     *
     * @param uuid        nonblank updated environment identifier
     * @param name        server-provided name, possibly null
     * @param description server-provided description, possibly null
     * @throws IllegalArgumentException if uuid is absent or blank
     */
    public UpdateEnvironmentResponse {
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Environment acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "UpdateEnvironmentResponse[content=redacted]";
    }
}
