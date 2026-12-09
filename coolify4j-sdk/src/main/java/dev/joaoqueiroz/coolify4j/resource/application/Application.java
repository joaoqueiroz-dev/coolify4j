package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Immutable application metadata. Sensitive configuration, nested settings and logs
 * are deliberately ignored. Missing values remain null; statuses/build packs are open strings.
 *
 * @param id            database identifier
 * @param uuid          opaque application identifier
 * @param name          display name
 * @param description   description
 * @param fqdn          configured URLs
 * @param status        server-reported status
 * @param buildPack     server-reported build pack
 * @param gitRepository repository reference, potentially sensitive
 * @param gitBranch     branch
 * @param environmentId environment database identifier
 */
public record Application(Long id, String uuid, String name, String description, String fqdn,
                          String status, String buildPack, String gitRepository, String gitBranch,
                          Long environmentId) {
    @Override
    public String toString() {
        return "Application[content=redacted]";
    }
}
