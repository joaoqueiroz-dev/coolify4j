package dev.joaoqueiroz.coolify4j.resource.deployment;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;

/**
 * Synchronous deployment operations; no automatic polling or SDK write retries.
 */
public interface Deployments {
    /**
     * Lists currently active executions, not all historical deployments.
     *
     * @return immutable executions with optional timestamps/logs; read is required and logs require sensitive access
     * @throws CoolifyException if execution or decoding fails
     */
    List<Deployment> list();

    /**
     * Gets an execution with optional timestamps and permission-dependent logs, without configuration snapshots.
     *
     * @param uuid nonblank deployment identifier without whitespace, controls, or dot segments
     * @return execution metadata; read is required and logs require sensitive access
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    Deployment get(String uuid);

    /**
     * Gets the first history page with skip 0 and take 10.
     *
     * @param applicationUuid opaque application identifier
     * @return history page with optional timestamps/logs; read is required and logs require sensitive access
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DeploymentHistory listForApplication(String applicationUuid);

    /**
     * Gets one history page without automatically loading additional pages.
     *
     * @param applicationUuid opaque application identifier
     * @param skip            nonnegative offset
     * @param take            positive page size
     * @return history page and total count; log visibility remains permission-dependent
     * @throws IllegalArgumentException if identifier or pagination is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DeploymentHistory listForApplication(String applicationUuid, int skip, int take);

    /**
     * Triggers one resource with force=false and cancel_previous=none.
     *
     * @param resourceUuid opaque resource identifier
     * @return server outcomes, not proof of successful execution
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    TriggerDeploymentResponse trigger(String resourceUuid);

    /**
     * Triggers selected resources/tags using POST /deploy. Requires deploy;
     * creating/changing a Docker image preview can also require write.
     * A 200 response can contain outcomes without execution UUIDs, or omit resources.
     *
     * @param request validated selection/options
     * @return immutable server-reported outcomes; inspect each individually
     * @throws IllegalArgumentException if the request is null
     * @throws CoolifyException         if execution or decoding fails
     */
    TriggerDeploymentResponse trigger(TriggerDeploymentRequest request);

    /**
     * Requests cancellation of a queued/in-progress execution using a bodyless POST.
     * Requires deploy; finished/failed/cancelled executions may return 400.
     *
     * @param uuid opaque deployment identifier
     * @return acknowledgement, not proof all remote cleanup completed
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    CancelDeploymentResponse cancel(String uuid);
}
