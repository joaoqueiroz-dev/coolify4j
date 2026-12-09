package dev.joaoqueiroz.coolify4j.resource.application.preview;

import java.util.List;
import java.util.Map;

/**
 * Partial acknowledgement of preview domain replacement. Other preview properties are not returned.
 *
 * @param uuid                 required preview UUID
 * @param pullRequestId        required positive preview identifier
 * @param domains              nullable public URLs
 * @param dockerComposeDomains nullable immutable service routing
 * @param domainPortOverrides  nullable immutable internal ports keyed by public URL
 */
public record UpdatePreviewDomainsResponse(String uuid, Integer pullRequestId, String domains,
                                           List<PreviewComposeDomain> dockerComposeDomains,
                                           Map<String, Integer> domainPortOverrides) {
    /**
     * Validates acknowledgement identity and snapshots nested collections.
     *
     * @param uuid                 nonblank preview UUID
     * @param pullRequestId        positive preview identifier
     * @param domains              nullable public URLs
     * @param dockerComposeDomains nullable service routing without null entries
     * @param domainPortOverrides  nullable internal ports without null entries
     */
    public UpdatePreviewDomainsResponse {
        if (uuid == null || uuid.isBlank() || pullRequestId == null || pullRequestId <= 0) {
            throw new IllegalArgumentException("Preview domain acknowledgement is incomplete.");
        }
        if (dockerComposeDomains != null) {
            if (dockerComposeDomains.stream().anyMatch(value -> value == null)) {
                throw new IllegalArgumentException("Preview service routing cannot contain null entries.");
            }
            dockerComposeDomains = List.copyOf(dockerComposeDomains);
        }
        if (domainPortOverrides != null) {
            domainPortOverrides = Map.copyOf(domainPortOverrides);
        }
    }

    @Override
    public String toString() {
        return "UpdatePreviewDomainsResponse[content=redacted]";
    }
}
