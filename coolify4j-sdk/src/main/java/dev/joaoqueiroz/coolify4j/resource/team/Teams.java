package dev.joaoqueiroz.coolify4j.resource.team;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;

/**
 * Synchronous, thread-safe team operations sharing the client's transport.
 * Requests remain scoped to the configured token's team; supplying an ID does not
 * switch teams. Reads require read permission and updates require write permission.
 * Server-side team membership, role, API access and token restrictions still apply.
 */
public interface Teams {
    /**
     * Lists visible teams using {@code GET /api/v1/teams}. In the inspected API,
     * this list is filtered to the token's team, not every team of its user.
     *
     * @return an immutable list; empty only if the server returns an empty array
     * @throws CoolifyException if execution or response decoding fails
     */
    List<Team> list();

    /**
     * Gets team metadata using {@code GET /api/v1/teams/{id}}. Another team's ID
     * produces an HTTP error; the SDK does not silently use the token's team instead.
     *
     * @param teamId nonnegative numeric ID, including zero for the root team
     * @return immutable metadata; unavailable fields remain null
     * @throws IllegalArgumentException if the ID is negative
     * @throws CoolifyException         if execution or decoding fails; 404 is not a null result
     */
    Team get(long teamId);

    /**
     * Lists members using {@code GET /api/v1/teams/{id}/members}. Roles are not
     * inferred from the hidden membership pivot. Returned emails may be sensitive.
     *
     * @param teamId nonnegative numeric ID, including zero for the root team
     * @return an immutable list of member metadata
     * @throws IllegalArgumentException if the ID is negative
     * @throws CoolifyException         if execution or decoding fails
     */
    List<TeamMember> members(long teamId);

    /**
     * Gets the token's team using {@code GET /api/v1/team}, without a preliminary
     * list request or fallback to deprecated aliases.
     *
     * @return immutable team metadata
     * @throws CoolifyException if execution or response decoding fails
     */
    Team current();

    /**
     * Lists the token's team members using {@code GET /api/v1/team/members}.
     *
     * @return immutable member metadata; explicit accessors may contain personal information
     * @throws CoolifyException if execution or response decoding fails
     */
    List<TeamMember> currentMembers();

    /**
     * Changes build-server fallback using {@code PATCH /api/v1/team}. Requires
     * write permission and a team owner/admin under the inspected server policy.
     * Enabling fallback permits future builds to run on the deployment server when
     * a dedicated build server is unavailable; this call does not trigger a build.
     *
     * <p>Only the explicit fallback flag is sent. The response must acknowledge the
     * team ID and fallback flag. No SDK retry or follow-up GET is performed. A
     * timeout or malformed response can leave the remote update outcome uncertain.
     *
     * @param request required explicit fallback value; false is sent, not omitted
     * @return server-reported team metadata, including its ID and fallback flag
     * @throws IllegalArgumentException if the request is null
     * @throws CoolifyException         if execution, decoding or acknowledgement validation fails
     */
    Team updateCurrent(UpdateTeamRequest request);
}
