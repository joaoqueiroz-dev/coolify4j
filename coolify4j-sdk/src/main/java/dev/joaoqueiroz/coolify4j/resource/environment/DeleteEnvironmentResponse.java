package dev.joaoqueiroz.coolify4j.resource.environment;

/**
 * Immutable acknowledgement returned by the environment operation.
 *
 * @param message server-provided message
 */
public record DeleteEnvironmentResponse(String message) {
    /**
     * Validates the acknowledgement field supplied by the inspected controller.
     *
     * @param message nonblank server acknowledgement
     * @throws IllegalArgumentException if message is absent or blank
     */
    public DeleteEnvironmentResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Environment acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "DeleteEnvironmentResponse[content=redacted]";
    }
}
