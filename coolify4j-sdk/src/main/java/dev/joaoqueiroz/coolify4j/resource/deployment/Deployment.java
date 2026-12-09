package dev.joaoqueiroz.coolify4j.resource.deployment;

/**
 * Immutable execution metadata. Unknown status values are preserved as strings;
 * logs, configuration snapshots, resource secrets, and dates are not exposed.
 *
 * @param id             numeric execution identifier, possibly null
 * @param deploymentUuid opaque deployment UUID, possibly null
 * @param status         server status, including unknown future values
 * @param commit         commit identifier, possibly null
 * @param serverId       numeric server identifier, possibly null
 * @param applicationId  upstream string application identifier, possibly null
 */
public record Deployment(Long id, String deploymentUuid, String status, String commit,
                         Long serverId, String applicationId) {
    @Override
    public String toString() {
        return "Deployment[metadata=redacted]";
    }
}
