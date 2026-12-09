package dev.joaoqueiroz.coolify4j.resource.application.preview;

import dev.joaoqueiroz.coolify4j.resource.application.ApplicationRedirect;

/**
 * Immutable replacement routing for a Compose service. Domain values are validated by the server.
 * Redirect omission preserves an existing policy; explicitly supplying null clears it.
 */
public final class PreviewComposeDomainRequest {
    private final String name;
    private final String domain;
    private final ApplicationRedirect redirect;
    private final boolean hasRedirect;

    private PreviewComposeDomainRequest(String name, String domain, ApplicationRedirect redirect,
                                        boolean hasRedirect) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Compose service name is required.");
        }
        this.name = name;
        this.domain = domain;
        this.redirect = redirect;
        this.hasRedirect = hasRedirect;
    }

    /**
     * Replaces a service's domains while preserving its stored redirect policy.
     *
     * @param name   nonblank service name
     * @param domain unchanged URLs; null or empty removes the service's domains
     * @return immutable entry with redirect omitted
     */
    public static PreviewComposeDomainRequest forService(String name, String domain) {
        return new PreviewComposeDomainRequest(name, domain, null, false);
    }

    /**
     * Copies this entry with a redirect policy, including explicit clearing.
     *
     * @param value redirect policy, or null to clear it explicitly
     * @return a new entry with an explicit redirect
     */
    public PreviewComposeDomainRequest withRedirect(ApplicationRedirect value) {
        return new PreviewComposeDomainRequest(name, domain, value, true);
    }

    /**
     * {@return service name}
     */
    public String name() {
        return name;
    }

    /**
     * {@return unchanged URLs, possibly null}
     */
    public String domain() {
        return domain;
    }

    /**
     * {@return nullable redirect policy}
     */
    public ApplicationRedirect redirect() {
        return redirect;
    }

    /**
     * {@return whether redirect is explicitly supplied, including null}
     */
    public boolean hasRedirect() {
        return hasRedirect;
    }

    @Override
    public String toString() {
        return "PreviewComposeDomainRequest[content=redacted]";
    }
}
