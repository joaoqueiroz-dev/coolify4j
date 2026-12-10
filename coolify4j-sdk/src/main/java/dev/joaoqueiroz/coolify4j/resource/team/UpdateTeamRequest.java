package dev.joaoqueiroz.coolify4j.resource.team;

/**
 * Explicit replacement of the authenticated team's build-server fallback flag.
 * Other team settings are not sent. Both true and false are intentional updates;
 * there is no implicit default, omitted value or null clearing.
 *
 * @param buildServerFallbackEnabled whether builds may use the deployment server
 *                                   when no usable dedicated build server is available
 */
public record UpdateTeamRequest(boolean buildServerFallbackEnabled) {
    @Override
    public String toString() {
        return "UpdateTeamRequest[content=redacted]";
    }
}
