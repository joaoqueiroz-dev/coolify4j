package dev.joaoqueiroz.coolify4j.resource.application.tag;

/**
 * Immutable metadata of a team tag assigned to an application.
 *
 * @param uuid      required opaque tag identifier
 * @param name      required server-normalized tag name
 * @param createdAt optional upstream timestamp, preserved without assuming a format
 * @param updatedAt optional upstream timestamp, preserved without assuming a format
 */
public record ApplicationTag(String uuid, String name, String createdAt, String updatedAt) {
    /**
     * Validates required metadata without inventing identifiers or names.
     *
     * @param uuid      tag identifier
     * @param name      tag name
     * @param createdAt optional creation timestamp
     * @param updatedAt optional update timestamp
     */
    public ApplicationTag {
        if (uuid == null || uuid.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Application tag metadata is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "ApplicationTag[content=redacted]";
    }
}
