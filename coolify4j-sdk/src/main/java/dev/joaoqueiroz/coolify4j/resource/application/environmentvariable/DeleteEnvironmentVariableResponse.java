package dev.joaoqueiroz.coolify4j.resource.application.environmentvariable;

/**
 * Immutable operation acknowledgement without a follow-up read or deployment.
 *
 * @param message required server acknowledgement
 */
public record DeleteEnvironmentVariableResponse(String message) {
    /**
     * Validates acknowledgement.
     *
     * @param message nonblank value
     */
    public DeleteEnvironmentVariableResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Environment variable acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "DeleteEnvironmentVariableResponse[content=redacted]";
    }
}
