package dev.joaoqueiroz.coolify4j.internal.team;

import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.team.Team;
import dev.joaoqueiroz.coolify4j.resource.team.TeamMember;
import dev.joaoqueiroz.coolify4j.resource.team.Teams;
import dev.joaoqueiroz.coolify4j.resource.team.UpdateTeamRequest;

/**
 * Internal team operations; not a supported public SDK contract.
 */
public final class DefaultTeams implements Teams {
    private final ApiTransport transport;

    /**
     * Creates immutable team operations using the client's shared transport.
     *
     * @param transport shared HTTP transport
     */
    public DefaultTeams(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<Team> list() {
        return transport.getList(Team.class, "teams");
    }

    @Override
    public Team get(long teamId) {
        validateId(teamId);
        return transport.getObject(Team.class, "teams", Long.toString(teamId));
    }

    @Override
    public List<TeamMember> members(long teamId) {
        validateId(teamId);
        return transport.getList(TeamMember.class, "teams", Long.toString(teamId), "members");
    }

    @Override
    public Team current() {
        return transport.getObject(Team.class, "team");
    }

    @Override
    public List<TeamMember> currentMembers() {
        return transport.getList(TeamMember.class, "team", "members");
    }

    @Override
    public Team updateCurrent(UpdateTeamRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Update team request is required.");
        }
        Map<String, Boolean> body = Map.of("is_build_server_fallback_enabled", request.buildServerFallbackEnabled());
        Team result = transport.patchObject(Team.class, body, 200, "team");
        if (result.id() == null || result.id() < 0 || result.isBuildServerFallbackEnabled() == null) {
            throw new CoolifySerializationException();
        }
        return result;
    }

    private static void validateId(long teamId) {
        if (teamId < 0) {
            throw new IllegalArgumentException("Team ID must be nonnegative.");
        }
    }
}
