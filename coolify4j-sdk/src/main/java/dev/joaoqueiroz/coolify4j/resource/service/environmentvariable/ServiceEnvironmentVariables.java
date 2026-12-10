package dev.joaoqueiroz.coolify4j.resource.service.environmentvariable;

import java.util.List;

import dev.joaoqueiroz.coolify4j.resource.service.ServiceOperationResponse;

/**
 * Thread-safe service-scoped variable operations. These do not support application preview/runtime/buildtime selectors.
 * All calls require the service manage-environment policy (write access), including listing.
 * No SDK retries, shared-reference resolution or implicit restarts are performed.
 */
public interface ServiceEnvironmentVariables {
    /**
     * Lists metadata; requires read token ability plus manage-environment access.
     *
     * @param serviceUuid opaque service identifier
     * @return immutable list; value/realValue may be absent
     */
    List<ServiceEnvironmentVariable> list(String serviceUuid);

    /**
     * Creates a new key, requiring write. Duplicate keys are rejected by Coolify (409).
     *
     * @param serviceUuid opaque service identifier
     * @param request     nonnull item; value may be omitted
     * @return created variable metadata with UUID (201), potentially without secrets
     */
    ServiceEnvironmentVariable create(String serviceUuid, ServiceEnvironmentVariableRequest request);

    /**
     * Updates by key, not variable UUID; omitted fields remain unchanged upstream. Keys cannot be renamed here.
     *
     * @param serviceUuid opaque service identifier
     * @param request     nonnull item; explicit null differs from omission for value/comment
     * @return updated variable metadata with UUID (201)
     */
    ServiceEnvironmentVariable update(String serviceUuid, ServiceEnvironmentVariableRequest request);

    /**
     * Creates or updates by key in order. The upstream batch is not transactional: earlier entries may persist
     * before a later error. Duplicate keys and caller order are transmitted unchanged.
     *
     * @param serviceUuid opaque service identifier
     * @param requests    nonempty list without null entries
     * @return immutable acknowledged variables (201), potentially without secrets
     */
    List<ServiceEnvironmentVariable> upsertAll(String serviceUuid, List<ServiceEnvironmentVariableRequest> requests);

    /**
     * Permanently deletes one service-owned variable by its UUID, requiring delete token ability and
     * manage-environment access. Deletion does not restart the service.
     *
     * @param serviceUuid  opaque service identifier
     * @param variableUuid opaque variable identifier
     * @return deletion acknowledgement (200)
     */
    ServiceOperationResponse delete(String serviceUuid, String variableUuid);
}
