package dev.joaoqueiroz.coolify4j.resource.environment;

/**
 * Immutable environment metadata. List responses omit description; fields may be
 * null when absent or explicitly null. Nested resources and dates are not exposed.
 *
 * @param id          numeric environment identifier
 * @param uuid        opaque public identifier, verified in controller output
 * @param name        server-normalized environment name
 * @param description optional description, absent from list responses
 */
public record Environment(Long id, String uuid, String name, String description) {
    @Override
    public String toString() {
        return "Environment[metadata=redacted]";
    }
}
