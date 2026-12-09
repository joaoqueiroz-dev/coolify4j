package dev.joaoqueiroz.coolify4j.resource.application.environmentvariable;

import java.util.List;

/**
 * Thread-safe application-scoped variable operations sharing the client transport.
 * HTTP/transport/decoding failures use common Coolify exceptions. No SDK retry,
 * reference resolution, deployment or completion polling is performed.
 */
public interface ApplicationEnvironmentVariables {
    /**
     * Lists regular and preview variables; read is required and values can be hidden.
     *
     * @param applicationUuid opaque application identifier
     * @return immutable variable list without fabricated secret values
     */
    List<ApplicationEnvironmentVariable> list(String applicationUuid);

    /**
     * Creates a variable; requires write and manage-environment policy.
     * Creating a regular variable may also create its preview copy upstream.
     *
     * @param applicationUuid opaque application identifier
     * @param request         nonnull item; value may be omitted
     * @return created variable UUID (201)
     */
    CreateEnvironmentVariableResponse create(String applicationUuid, EnvironmentVariableRequest request);

    /**
     * Updates by key and preview, not by variable UUID; key cannot be renamed here.
     *
     * @param applicationUuid opaque application identifier
     * @param request         nonnull item; omitted values/flags remain unchanged upstream
     * @return variable metadata (201), potentially without value/realValue
     */
    ApplicationEnvironmentVariable update(String applicationUuid, EnvironmentVariableRequest request);

    /**
     * Bulk create/update by key and preview. The batch is not transactional.
     * Earlier entries can persist before a later error; order and duplicates are sent unchanged.
     *
     * @param applicationUuid opaque application identifier
     * @param requests        nonempty list without null items
     * @return immutable server-reported variables (201), with potentially hidden values
     */
    List<ApplicationEnvironmentVariable> upsertAll(String applicationUuid, List<EnvironmentVariableRequest> requests);

    /**
     * Deletes exactly one application-owned variable by its UUID, requiring delete.
     *
     * @param applicationUuid opaque application identifier
     * @param variableUuid    opaque variable identifier
     * @return deletion acknowledgement (200)
     */
    DeleteEnvironmentVariableResponse delete(String applicationUuid, String variableUuid);
}
