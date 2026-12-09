package dev.joaoqueiroz.coolify4j.resource.application.destination;

import java.util.List;

/**
 * Synchronous, thread-safe application destination associations sharing the client transport.
 * Operations do not provision destinations, migrate applications, deploy, retry, or poll.
 * Team ownership and resource/server policies remain authoritative upstream.
 */
public interface ApplicationDestinations {
    /**
     * Lists primary and additional destination metadata; requires read and application view permission.
     *
     * @param applicationUuid opaque application identifier
     * @return immutable metadata list, possibly empty
     */
    List<ApplicationDestination> list(String applicationUuid);

    /**
     * Attaches an existing standalone Docker destination on another server; requires write,
     * application update permission and placement permission on the target server.
     * Duplicate, same-server, Compose, persistent-volume and incompatible-proxy cases are rejected upstream.
     * This changes the association without starting a deployment.
     *
     * @param applicationUuid opaque application identifier
     * @param request         existing destination identifier
     * @return attachment acknowledgement (201)
     */
    AddApplicationDestinationResponse add(String applicationUuid, AddApplicationDestinationRequest request);

    /**
     * Detaches an additional association; requires delete and application update permission.
     * The primary destination cannot be removed. This endpoint does not delete the destination,
     * stop containers, or remove deployed resources.
     *
     * @param applicationUuid opaque application identifier
     * @param destinationUuid opaque additional destination identifier
     * @return detachment acknowledgement (200)
     */
    RemoveApplicationDestinationResponse remove(String applicationUuid, String destinationUuid);
}
