package dev.joaoqueiroz.coolify4j.resource.application.preview;

import java.util.List;
import java.util.Map;

/**
 * Immutable server-reported preview metadata. Missing or redacted properties remain null;
 * status and provider strings preserve future values. Dates retain their server representation.
 *
 * @param uuid                   preview UUID
 * @param pullRequestId          application-scoped preview identifier
 * @param pullRequestHtmlUrl     optional request URL
 * @param gitType                optional provider
 * @param status                 current runtime status, not deployment completion
 * @param domains                optional public URLs without internal port overrides
 * @param dockerComposeDomains   optional immutable service routing
 * @param domainPortOverrides    optional immutable internal ports keyed by public URL
 * @param dockerRegistryImageTag optional preview image tag
 * @param lastOnlineAt           optional server timestamp
 * @param createdAt              optional creation timestamp
 * @param updatedAt              optional update timestamp
 */
public record ApplicationPreview(String uuid, Integer pullRequestId, String pullRequestHtmlUrl, String gitType,
                                 String status, String domains, List<PreviewComposeDomain> dockerComposeDomains,
                                 Map<String, Integer> domainPortOverrides, String dockerRegistryImageTag,
                                 String lastOnlineAt, String createdAt, String updatedAt) {
    /**
     * Takes immutable snapshots without inventing missing values.
     *
     * @param uuid                   preview UUID
     * @param pullRequestId          application-scoped identifier
     * @param pullRequestHtmlUrl     nullable request URL
     * @param gitType                nullable provider
     * @param status                 nullable runtime status
     * @param domains                nullable public URLs
     * @param dockerComposeDomains   nullable service routing without null entries
     * @param domainPortOverrides    nullable URL-to-port map without null entries
     * @param dockerRegistryImageTag nullable image tag
     * @param lastOnlineAt           nullable timestamp
     * @param createdAt              nullable timestamp
     * @param updatedAt              nullable timestamp
     */
    public ApplicationPreview {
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
        return "ApplicationPreview[content=redacted]";
    }
}
