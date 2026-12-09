package dev.joaoqueiroz.coolify4j.resource.project;

/**
 * Immutable project creation payload. Server-side length, character, and permission
 * rules remain authoritative. A null description is omitted from JSON.
 *
 * @param name        nonblank project name, preserved without trimming
 * @param description optional description
 */
public record CreateProjectRequest(String name, String description) {
    /**
     * Validates the required name without echoing request content.
     *
     * @param name        nonblank project name
     * @param description optional description
     * @throws IllegalArgumentException if name is null or blank
     */
    public CreateProjectRequest {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Project name is required and must not be blank.");
        }
    }

    @Override
    public String toString() {
        return "CreateProjectRequest[content=redacted]";
    }
}
