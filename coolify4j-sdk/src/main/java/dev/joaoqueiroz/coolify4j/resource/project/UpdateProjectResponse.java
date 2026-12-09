package dev.joaoqueiroz.coolify4j.resource.project;

/**
 * Immutable acknowledgement returned by the project operation.
 *
 * @param uuid        server-provided uuid
 * @param name        server-provided name
 * @param description server-provided description
 */
public record UpdateProjectResponse(String uuid, String name, String description) {
    /**
     * Validates the acknowledgement field supplied by the inspected controller.
     *
     * @param uuid        nonblank updated project identifier
     * @param name        server-provided name, possibly null
     * @param description server-provided description, possibly null
     * @throws IllegalArgumentException if uuid is absent or blank
     */
    public UpdateProjectResponse {
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Project acknowledgement is missing a required field.");
        }
    }

    @Override
    public String toString() {
        return "UpdateProjectResponse[content=redacted]";
    }
}
