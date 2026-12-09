package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Start/restart outcome, potentially referencing an existing execution when skipped.
 *
 * @param message        required outcome
 * @param deploymentUuid server execution identifier; no new-execution guarantee
 */
public record ApplicationDeploymentResponse(String message, String deploymentUuid) {
    /**
     * Validates reported outcome.
     *
     * @param message        nonblank message
     * @param deploymentUuid nonblank execution identifier
     */
    public ApplicationDeploymentResponse {
        if (message == null || message.isBlank() || deploymentUuid == null || deploymentUuid.isBlank()) {
            throw new IllegalArgumentException("Application deployment acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "ApplicationDeploymentResponse[content=redacted]";
    }
}
