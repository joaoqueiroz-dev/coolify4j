package dev.joaoqueiroz.coolify4j.resource.project;

/**
 * Immutable project metadata returned by Coolify. Fields may be null when omitted
 * or explicitly null in a response. Unknown response fields are ignored.
 *
 * @param id          internal numeric identifier
 * @param uuid        opaque public identifier, not necessarily an RFC 4122 UUID
 * @param name        project name
 * @param description optional project description
 */
public record Project(Long id, String uuid, String name, String description) {
    @Override
    public String toString() {
        return "Project[metadata=redacted]";
    }
}
