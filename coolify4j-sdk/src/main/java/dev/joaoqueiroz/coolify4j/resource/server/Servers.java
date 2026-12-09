package dev.joaoqueiroz.coolify4j.resource.server;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;

/**
 * Synchronous, thread-safe core server operations. Server endpoints are team-level
 * and may reject tokens limited to selected projects/resources. Writes do not
 * retry in the SDK; an acknowledgement does not imply completion of remote jobs.
 */
public interface Servers {
    /**
     * Lists server metadata. Requires read permission.
     *
     * @return immutable results; sensitive or missing fields may be null
     * @throws CoolifyException if execution or decoding fails
     */
    List<Server> list();

    /**
     * Gets server metadata without requesting nested resources.
     *
     * @param uuid nonblank opaque identifier without whitespace, controls, or dot segments
     * @return server metadata
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    Server get(String uuid);

    /**
     * Registers an existing SSH server. Requires write permission and an existing
     * team private-key UUID; this does not create a cloud-provider instance.
     * instantValidate may queue validation. Without sshHostKey the server uses
     * trust on first use, according to upstream policy.
     *
     * @param request immutable registration payload
     * @return created UUID acknowledgement (201), not completed validation
     * @throws IllegalArgumentException if the request is null
     * @throws CoolifyException         if execution or decoding fails
     */
    CreateServerResponse create(CreateServerRequest request);

    /**
     * Updates supplied keys only. Requires write permission; changing proxy type
     * also requires deploy and may start a proxy asynchronously. Explicit null is
     * sent as supplied; acceptance and normalization depend on the field/server.
     *
     * @param uuid    opaque server identifier
     * @param request nonempty immutable partial update
     * @return UUID acknowledgement (201), not a complete Server
     * @throws IllegalArgumentException if the identifier or request is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    UpdateServerResponse update(String uuid, UpdateServerRequest request);

    /**
     * Deletes with conservative SDK options (all flags false). Server deletion can
     * still change records, links, or remote state; it is not a dry run.
     *
     * @param uuid opaque server identifier
     * @return server acknowledgement (200)
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DeleteServerResponse delete(String uuid);

    /**
     * Deletes using explicit query options. Requires delete permission and may
     * require deploy for force/provider deletion. Nonempty and local-host servers
     * have upstream restrictions. Remote cleanup/provider deletion may be queued.
     *
     * @param uuid    opaque server identifier
     * @param options explicit choices; null is rejected
     * @return acknowledgement, not completion of a queued job
     * @throws IllegalArgumentException if the identifier or options are invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DeleteServerResponse delete(String uuid, DeleteServerOptions options);
}
