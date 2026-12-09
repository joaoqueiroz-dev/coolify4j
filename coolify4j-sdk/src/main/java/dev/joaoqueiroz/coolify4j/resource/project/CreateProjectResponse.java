package dev.joaoqueiroz.coolify4j.resource.project;

/**
 * Immutable acknowledgement returned by the project operation.
 *
 * @param uuid server-provided uuid
 */
public record CreateProjectResponse(String uuid) {
    /**
     * Validates the acknowledgement field supplied by the inspected controller.
     *
     * @param uuid nonblank created project identifier
     * @throws IllegalArgumentException if uuid is absent or blank
     */
    public CreateProjectResponse {
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Project acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "CreateProjectResponse[content=redacted]";
    }
}
