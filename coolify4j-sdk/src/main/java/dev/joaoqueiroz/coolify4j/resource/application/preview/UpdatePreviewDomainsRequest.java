package dev.joaoqueiroz.coolify4j.resource.application.preview;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Immutable domain replacement in exactly one application mode. The server validates URLs,
 * duplicate domains, eligible Compose services, ports, and domain ownership conflicts.
 */
public final class UpdatePreviewDomainsRequest {
    private final String domains;
    private final List<PreviewComposeDomainRequest> dockerComposeDomains;
    private final boolean forceDomainOverride;

    private UpdatePreviewDomainsRequest(String domains, List<PreviewComposeDomainRequest> dockerComposeDomains,
                                        boolean forceDomainOverride) {
        this.domains = domains;
        this.dockerComposeDomains = dockerComposeDomains;
        this.forceDomainOverride = forceDomainOverride;
    }

    /**
     * Replaces the domains of a regular application preview.
     *
     * @param value unchanged comma-separated URLs; null or empty removes regular preview domains
     * @return regular application replacement
     */
    public static UpdatePreviewDomainsRequest domains(String value) {
        return new UpdatePreviewDomainsRequest(value, null, false);
    }

    /**
     * Replaces Compose routing. Services absent from this list lose their domains.
     *
     * @param values nonnull list without null entries or duplicate service names; empty clears all domains
     * @return Compose replacement containing an immutable list snapshot
     */
    public static UpdatePreviewDomainsRequest composeDomains(List<PreviewComposeDomainRequest> values) {
        if (values == null || values.stream().anyMatch(value -> value == null)) {
            throw new IllegalArgumentException("Compose domain entries are required and cannot contain null.");
        }
        List<PreviewComposeDomainRequest> snapshot = List.copyOf(values);
        Set<String> serviceNames = new HashSet<>();
        for (PreviewComposeDomainRequest entry : snapshot) {
            if (!serviceNames.add(entry.name())) {
                throw new IllegalArgumentException("Compose domain service names must be distinct.");
            }
        }
        return new UpdatePreviewDomainsRequest(null, snapshot, false);
    }

    /**
     * Copies this replacement with an explicit domain-conflict policy.
     *
     * @param value true to accept server domain conflicts and their routing consequences
     * @return a new replacement with the explicit conflict choice
     */
    public UpdatePreviewDomainsRequest withForceDomainOverride(boolean value) {
        return new UpdatePreviewDomainsRequest(domains, dockerComposeDomains, value);
    }

    /**
     * {@return regular preview URLs, possibly null}
     */
    public String domains() {
        return domains;
    }

    /**
     * {@return immutable Compose entries, or null in regular mode}
     */
    public List<PreviewComposeDomainRequest> dockerComposeDomains() {
        return dockerComposeDomains;
    }

    /**
     * {@return explicit conflict override choice}
     */
    public boolean forceDomainOverride() {
        return forceDomainOverride;
    }

    @Override
    public String toString() {
        return "UpdatePreviewDomainsRequest[content=redacted]";
    }
}
