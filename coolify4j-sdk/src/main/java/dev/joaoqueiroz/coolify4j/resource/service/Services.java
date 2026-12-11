package dev.joaoqueiroz.coolify4j.resource.service;

import java.util.List;

import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariables;

/**
 * Thread-safe synchronous service operations sharing the client transport and error handling.
 * No SDK retry, automatic deployment polling or real-time health check is performed.
 * Token abilities are additionally constrained by team/resource access policies.
 */
public interface Services {
    /**
     * {@return immutable visible service metadata; requires read}
     */
    List<Service> list();

    /**
     * Looks up stack metadata, without exposing nested sub-resource models.
     *
     * @param uuid opaque service UUID
     * @return metadata (200); sensitive Compose fields may be absent
     */
    Service get(String uuid);

    /**
     * Creates a one-click or Compose service (write and create/placement policy).
     * Immediate deployment additionally requires deploy. It is disabled by default.
     *
     * @param request nonnull creation request with one fixed source
     * @return created UUID and immutable domains (201), not deployment completion
     */
    CreateServiceResponse create(CreateServiceRequest request);

    /**
     * Queues startup; requires deploy. An already running service is rejected upstream (400).
     *
     * @param uuid opaque service UUID
     * @return queue acknowledgement (200)
     */
    ServiceOperationResponse start(String uuid);

    /**
     * Queues stop with optional Docker cleanup disabled; requires deploy.
     *
     * @param uuid opaque service UUID
     * @return queue acknowledgement (200)
     */
    ServiceOperationResponse stop(String uuid);

    /**
     * Queues stop; an already stopped/exited service is rejected upstream (400).
     *
     * @param uuid    opaque service UUID
     * @param options nonnull explicit Docker cleanup choice
     * @return queue acknowledgement (200)
     */
    ServiceOperationResponse stop(String uuid, StopServiceOptions options);

    /**
     * Queues restart without requesting latest images; requires deploy.
     *
     * @param uuid opaque service UUID
     * @return queue acknowledgement (200)
     */
    ServiceOperationResponse restart(String uuid);

    /**
     * Queues restart with an explicit latest-image pull choice; requires deploy.
     *
     * @param uuid    opaque service UUID
     * @param options nonnull restart options
     * @return queue acknowledgement (200)
     */
    ServiceOperationResponse restart(String uuid, RestartServiceOptions options);

    /**
     * Deletes the record and queues resource removal; requires delete and resource deletion policy.
     * Cleanup flags are always explicit, overriding upstream defaults. This never means record-only deletion.
     *
     * @param uuid    opaque service UUID
     * @param options nonnull cleanup choices
     * @return deletion queue acknowledgement (200)
     */
    ServiceOperationResponse delete(String uuid, DeleteServiceOptions options);

    /**
     * {@return service-scoped environment-variable operations sharing this transport}
     */
    ServiceEnvironmentVariables environmentVariables();
}
