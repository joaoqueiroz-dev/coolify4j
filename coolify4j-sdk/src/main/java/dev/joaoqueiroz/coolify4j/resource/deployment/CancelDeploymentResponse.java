package dev.joaoqueiroz.coolify4j.resource.deployment;

/**
 * Cancellation acknowledgement; not proof every remote process or cleanup finished.
 *
 * @param message        nonblank server message
 * @param deploymentUuid nonblank deployment identifier
 * @param status         nonblank status, preserving unknown future values
 */
public record CancelDeploymentResponse(String message, String deploymentUuid, String status) {
    /**
     * Validates the controller's acknowledgement fields.
     *
     * @param message        nonblank message
     * @param deploymentUuid nonblank deployment identifier
     * @param status         nonblank status
     * @throws IllegalArgumentException if a required field is missing
     */
    public CancelDeploymentResponse {
        if (message == null || message.isBlank() || deploymentUuid == null || deploymentUuid.isBlank()
                || status == null || status.isBlank()) {
            throw new IllegalArgumentException("Deployment cancellation acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "CancelDeploymentResponse[content=redacted]";
    }
}
