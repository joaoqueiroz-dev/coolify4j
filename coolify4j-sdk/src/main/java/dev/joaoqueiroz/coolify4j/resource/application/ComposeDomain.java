package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Immutable per-service Docker Compose routing; these are configuration entries, not storage.
 *
 * @param name     service name
 * @param domain   comma-separated service URLs, nullable as allowed by the server
 * @param redirect optional redirect policy
 */
public record ComposeDomain(String name, String domain, ApplicationRedirect redirect) {
    /**
     * Validates the required service name.
     *
     * @param name     nonblank service
     * @param domain   unchanged URLs
     * @param redirect optional policy
     */
    public ComposeDomain {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Compose service name is required.");
        }
    }

    @Override
    public String toString() {
        return "ComposeDomain[content=redacted]";
    }
}
