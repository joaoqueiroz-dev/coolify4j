package dev.joaoqueiroz.coolify4j.resource.environment;

/**
 * Environment creation payload. Only name is supported by the endpoint.
 *
 * @param name nonblank name; server validation and normalization remain authoritative
 */
public record CreateEnvironmentRequest(String name) {
    /**
     * Validates the required name without echoing input.
     *
     * @param name nonblank environment name
     * @throws IllegalArgumentException if name is null or blank
     */
    public CreateEnvironmentRequest {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Environment name is required and must not be blank.");
        }
    }

    @Override
    public String toString() {
        return "CreateEnvironmentRequest[content=redacted]";
    }
}
