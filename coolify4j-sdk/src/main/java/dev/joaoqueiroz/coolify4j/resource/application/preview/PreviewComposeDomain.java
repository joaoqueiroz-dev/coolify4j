package dev.joaoqueiroz.coolify4j.resource.application.preview;

/**
 * Server-reported preview routing for one Compose service. Unknown redirect policies are retained.
 *
 * @param name     nullable service name
 * @param domain   nullable server-reported URLs
 * @param redirect nullable redirect policy
 */
public record PreviewComposeDomain(String name, String domain, String redirect) {
    @Override
    public String toString() {
        return "PreviewComposeDomain[content=redacted]";
    }
}
