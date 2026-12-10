package dev.joaoqueiroz.coolify4j.resource.team;

/**
 * Immutable team metadata. Missing or redacted fields remain null; unknown fields,
 * nested members, notification settings and other team settings are ignored.
 *
 * @param id                           numeric identifier; zero identifies the root team
 * @param name                         team name
 * @param description                  optional description
 * @param personalTeam                 whether this is a personal team
 * @param isBuildServerFallbackEnabled whether builds may fall back to the deployment server
 */
public record Team(Long id, String name, String description, Boolean personalTeam,
                   Boolean isBuildServerFallbackEnabled) {
    @Override
    public String toString() {
        return "Team[metadata=redacted]";
    }
}
