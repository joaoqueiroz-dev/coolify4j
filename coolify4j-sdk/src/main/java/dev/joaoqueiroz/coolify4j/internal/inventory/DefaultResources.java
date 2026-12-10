package dev.joaoqueiroz.coolify4j.internal.inventory;

import java.util.List;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.inventory.Resource;
import dev.joaoqueiroz.coolify4j.resource.inventory.Resources;

/**
 * Internal inventory implementation, outside the supported public API.
 */
public final class DefaultResources implements Resources {
    private final ApiTransport transport;

    /**
     * Creates stateless resource operations sharing one transport.
     *
     * @param transport shared client transport
     */
    public DefaultResources(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<Resource> list() {
        return transport.getList(Resource.class, "resources");
    }
}
