package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Immutable server metadata. Nested settings, resources, logs, credentials, and
 * additive fields are ignored. Missing/redacted fields may be null.
 *
 * @param id          numeric identifier
 * @param uuid        opaque public identifier
 * @param name        server name
 * @param description optional description
 * @param ip          IP address or hostname
 * @param port        SSH port
 * @param user        SSH username
 */
public record Server(Long id, String uuid, String name, String description, String ip, Integer port, String user) {
    @Override
    public String toString() {
        return "Server[metadata=redacted]";
    }
}
