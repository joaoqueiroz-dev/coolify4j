package dev.joaoqueiroz.coolify4j.resource.deployment;

/**
 * Immutable execution metadata and optional sensitive build logs. Unknown status values and server timestamp
 * strings are preserved unchanged. Logs may be absent when permission is insufficient; null is not an empty log.
 * Logs retain the upstream string representation, which can contain a JSON-encoded array of log entries.
 * Configuration snapshots and nested resource secrets remain outside this contract. Text representations redact
 * content.
 *
 * @param id              numeric execution identifier, possibly null
 * @param deploymentUuid  opaque deployment UUID, possibly null
 * @param status          server status, including unknown future values
 * @param commit          commit identifier, possibly null
 * @param serverId        numeric server identifier, possibly null
 * @param applicationId   upstream string application identifier, possibly null
 * @param logs            sensitive raw log string, possibly null or empty; not parsed or resolved by the SDK
 * @param createdAt       nullable unchanged server creation timestamp
 * @param updatedAt       nullable unchanged server update timestamp; not an execution completion time
 * @param deployStartedAt nullable unchanged deploy-phase start timestamp; not the start of the whole job/build
 * @param finishedAt      nullable unchanged upstream finish timestamp
 */
public record Deployment(Long id, String deploymentUuid, String status, String commit,
                         Long serverId, String applicationId, String logs, String createdAt, String updatedAt,
                         String deployStartedAt, String finishedAt) {
    /**
     * Retains the original metadata constructor, leaving new observability fields absent.
     *
     * @param id             numeric execution identifier, possibly null
     * @param deploymentUuid opaque deployment UUID, possibly null
     * @param status         unchanged server status, possibly null
     * @param commit         commit identifier, possibly null
     * @param serverId       numeric server identifier, possibly null
     * @param applicationId  upstream string application identifier, possibly null
     */
    public Deployment(Long id, String deploymentUuid, String status, String commit,
                      Long serverId, String applicationId) {
        this(id, deploymentUuid, status, commit, serverId, applicationId, null, null, null, null, null);
    }

    @Override
    public String toString() {
        return "Deployment[metadata=redacted]";
    }
}
