package dev.joaoqueiroz.coolify4j.resource.deployment;

import java.util.List;

/**
 * Immutable server-reported outcomes; HTTP 200 does not imply all resources deployed.
 * Requested resources may be skipped and absent from this list.
 *
 * @param deployments required outcome list
 * @param messages    unassociated messages from tag-based responses, potentially sensitive
 */
public record TriggerDeploymentResponse(List<DeploymentTriggerResult> deployments, List<String> messages) {
    /**
     * Validates the envelope and snapshots its entries.
     *
     * @param deployments required list without null entries
     * @param messages    required list without null entries
     * @throws IllegalArgumentException if the list is absent or contains null
     */
    public TriggerDeploymentResponse {
        if (deployments == null || deployments.stream().anyMatch(java.util.Objects::isNull)
                || messages == null || messages.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Deployment trigger response must contain valid outcomes.");
        }
        deployments = List.copyOf(deployments);
        messages = List.copyOf(messages);
    }

    /**
     * Creates outcomes without unassociated tag messages.
     *
     * @param deployments required outcome list
     */
    public TriggerDeploymentResponse(List<DeploymentTriggerResult> deployments) {
        this(deployments, List.of());
    }

    @Override
    public String toString() {
        return "TriggerDeploymentResponse[content=redacted]";
    }
}
