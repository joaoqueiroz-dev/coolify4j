package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * One explicit storage selector for PATCH bodies. UUID is preferred; numeric IDs
 * are supported for the inspected controller's legacy selector.
 *
 * @param uuid opaque UUID, or null when selecting by ID
 * @param id   positive database ID, or null when selecting by UUID
 */
public record StorageReference(String uuid, Long id) {
    /**
     * Requires exactly one selector.
     *
     * @param uuid optional UUID
     * @param id   optional positive ID
     */
    public StorageReference {
        if ((uuid == null) == (id == null)) {
            throw new IllegalArgumentException("Exactly one storage UUID or ID is required.");
        }
        if (uuid != null) {
            StorageValidation.identifier(uuid);
        }
        if (id != null && id < 1) {
            throw new IllegalArgumentException("Storage ID must be positive.");
        }
    }

    /**
     * Selects by opaque UUID.
     *
     * @param uuid UUID
     * @return immutable selector
     */
    public static StorageReference byUuid(String uuid) {
        return new StorageReference(uuid, null);
    }

    /**
     * Selects by numeric ID.
     *
     * @param id positive ID
     * @return immutable selector
     */
    public static StorageReference byId(long id) {
        return new StorageReference(null, id);
    }

    @Override
    public String toString() {
        return "StorageReference[content=redacted]";
    }
}
