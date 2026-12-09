package dev.joaoqueiroz.coolify4j.resource.deployment;

import java.util.List;

/**
 * One immutable application history page. Count is the server's total, not page size.
 *
 * @param count       nonnegative total execution count
 * @param deployments immutable page results, possibly empty
 */
public record DeploymentHistory(Long count, List<Deployment> deployments) {
    /**
     * Validates the envelope without fabricating missing pagination data.
     *
     * @param count       nonnegative total
     * @param deployments required page list without null elements
     * @throws IllegalArgumentException if required pagination data is invalid
     */
    public DeploymentHistory {
        if (count == null || count < 0 || deployments == null
                || deployments.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Deployment history must contain a count and a valid page.");
        }
        deployments = List.copyOf(deployments);
    }

    @Override
    public String toString() {
        return "DeploymentHistory[content=redacted]";
    }
}
