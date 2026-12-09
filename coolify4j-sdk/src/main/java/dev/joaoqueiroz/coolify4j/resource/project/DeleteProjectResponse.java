package dev.joaoqueiroz.coolify4j.resource.project;

/**
 * Immutable acknowledgement returned by the project operation.
 *
 * @param message server-provided message
 */
public record DeleteProjectResponse(String message) {
    /**
     * Validates the acknowledgement field supplied by the inspected controller.
     *
     * @param message nonblank server acknowledgement
     * @throws IllegalArgumentException if message is absent or blank
     */
    public DeleteProjectResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Project acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "DeleteProjectResponse[content=redacted]";
    }
}
