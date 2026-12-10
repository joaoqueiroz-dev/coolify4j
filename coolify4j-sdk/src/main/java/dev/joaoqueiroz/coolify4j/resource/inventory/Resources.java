package dev.joaoqueiroz.coolify4j.resource.inventory;

import java.util.List;

/**
 * Thread-safe synchronous unified inventory sharing the client's transport and error handling.
 * The SDK adds no caching, retries, permission preflights or completion polling.
 */
public interface Resources {
    /**
     * Lists visible applications, service stacks and standalone databases in one request.
     * Requires read token ability and the server's team/resource access policies.
     * No pagination, filters or ordering guarantee are documented for the inspected endpoint.
     *
     * @return immutable common metadata (200); unavailable fields remain null
     */
    List<Resource> list();
}
