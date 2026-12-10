package dev.joaoqueiroz.coolify4j.resource.inventory;

/**
 * Immutable common inventory metadata for an application, service stack or standalone database.
 * Unknown type/status values and server timestamp strings are preserved. Missing metadata remains null.
 * Resource-specific settings, credentials and nested objects are deliberately not exposed.
 *
 * @param uuid          opaque resource UUID
 * @param name          resource name
 * @param description   optional description
 * @param type          upstream discriminator, such as application, service or standalone-postgresql
 * @param status        server-reported aggregate status, not a live health probe
 * @param environmentId numeric environment identifier for grouping, possibly null
 * @param createdAt     unchanged creation timestamp, possibly null
 * @param updatedAt     unchanged update timestamp, possibly null
 */
public record Resource(String uuid, String name, String description, String type, String status,
                       Long environmentId, String createdAt, String updatedAt) {
    @Override
    public String toString() {
        return "Resource[metadata=redacted]";
    }
}
