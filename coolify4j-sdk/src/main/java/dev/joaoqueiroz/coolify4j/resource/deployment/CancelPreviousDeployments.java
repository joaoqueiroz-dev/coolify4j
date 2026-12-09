package dev.joaoqueiroz.coolify4j.resource.deployment;

/**
 * Explicit policy for older API/webhook/MCP deployments selected by the server.
 */
public enum CancelPreviousDeployments {
    /**
     * Do not cancel previous deployments.
     */
    NONE,
    /**
     * Cancel older queued deployments in the server's matching scope.
     */
    QUEUED,
    /**
     * Also cancel matching builds that have not started replacing containers.
     */
    BUILDING
}
