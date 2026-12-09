package dev.joaoqueiroz.coolify4j.resource.application.environmentvariable;

/**
 * Immutable operation acknowledgement without a follow-up read or deployment.
 *
 * @param uuid required server acknowledgement
 */
public record CreateEnvironmentVariableResponse(String uuid) {
    /**
     * Validates acknowledgement.
     *
     * @param uuid nonblank value
     */
    public CreateEnvironmentVariableResponse {
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Environment variable acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "CreateEnvironmentVariableResponse[content=redacted]";
    }
}
