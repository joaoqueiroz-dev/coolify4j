package dev.joaoqueiroz.coolify4j.resource.deployment;

/**
 * One server-reported trigger outcome, not proof that an execution succeeded.
 * Services/databases and failed or skipped requests may have no deployment UUID.
 *
 * @param message        optional server message; treat as potentially sensitive
 * @param resourceUuid   optional resource identifier
 * @param deploymentUuid optional execution identifier; may refer to an existing execution
 */
public record DeploymentTriggerResult(String message, String resourceUuid, String deploymentUuid) {
    /**
     * Requires at least one meaningful field without interpreting server prose.
     *
     * @param message        optional server message
     * @param resourceUuid   optional resource identifier
     * @param deploymentUuid optional execution identifier
     * @throws IllegalArgumentException if the entry has no meaningful fields
     */
    public DeploymentTriggerResult {
        if ((message == null || message.isBlank()) && (resourceUuid == null || resourceUuid.isBlank())
                && (deploymentUuid == null || deploymentUuid.isBlank())) {
            throw new IllegalArgumentException("Deployment trigger result must contain outcome information.");
        }
    }

    /**
     * {@return whether an execution identifier was provided; not a success/completion flag}
     */
    public boolean hasDeploymentUuid() {
        return deploymentUuid != null && !deploymentUuid.isBlank();
    }

    @Override
    public String toString() {
        return "DeploymentTriggerResult[content=redacted]";
    }
}
