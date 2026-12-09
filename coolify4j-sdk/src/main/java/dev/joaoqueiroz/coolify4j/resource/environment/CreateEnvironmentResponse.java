package dev.joaoqueiroz.coolify4j.resource.environment;

/**
 * Immutable acknowledgement returned by the environment operation.
 *
 * @param uuid server-provided uuid
 */
public record CreateEnvironmentResponse(String uuid) {
    /**
     * Validates the acknowledgement field supplied by the inspected controller.
     *
     * @param uuid nonblank created environment identifier
     * @throws IllegalArgumentException if uuid is absent or blank
     */
    public CreateEnvironmentResponse {
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Environment acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "CreateEnvironmentResponse[content=redacted]";
    }
}
