package dev.joaoqueiroz.coolify4j.internal.service;

import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceRequest;
import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceResponse;
import dev.joaoqueiroz.coolify4j.resource.service.DeleteServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.RestartServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.Service;
import dev.joaoqueiroz.coolify4j.resource.service.ServiceOperationResponse;
import dev.joaoqueiroz.coolify4j.resource.service.Services;
import dev.joaoqueiroz.coolify4j.resource.service.StopServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariables;

/**
 * Internal service implementation, outside the supported public API.
 */
public final class DefaultServices implements Services {
    private final ApiTransport transport;
    private final ServiceEnvironmentVariables environmentVariables;

    /**
     * Creates stateless resource operations sharing one transport.
     *
     * @param transport shared client transport
     */
    public DefaultServices(ApiTransport transport) {
        this.transport = transport;
        this.environmentVariables = new DefaultServiceEnvironmentVariables(transport);
    }

    @Override
    public List<Service> list() {
        return transport.getList(Service.class, "services");
    }

    @Override
    public Service get(String uuid) {
        ServiceValidation.identifier(uuid);
        return transport.getObject(Service.class, "services", uuid);
    }

    @Override
    public CreateServiceResponse create(CreateServiceRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Create service request is required.");
        }
        return transport.postObject(CreateServiceResponse.class, ServicePayloads.create(request), 201, "services");
    }

    @Override
    public ServiceOperationResponse start(String uuid) {
        ServiceValidation.identifier(uuid);
        return transport.postObject(ServiceOperationResponse.class, null, 200, "services", uuid, "start");
    }

    @Override
    public ServiceOperationResponse stop(String uuid) {
        return stop(uuid, StopServiceOptions.defaults());
    }

    @Override
    public ServiceOperationResponse stop(String uuid, StopServiceOptions options) {
        ServiceValidation.identifier(uuid);
        if (options == null) {
            throw new IllegalArgumentException("Stop service options are required.");
        }
        return transport.postWithQuery(ServiceOperationResponse.class,
                Map.of("docker_cleanup", Boolean.toString(options.dockerCleanup())), "services", uuid, "stop");
    }

    @Override
    public ServiceOperationResponse restart(String uuid) {
        return restart(uuid, RestartServiceOptions.defaults());
    }

    @Override
    public ServiceOperationResponse restart(String uuid, RestartServiceOptions options) {
        ServiceValidation.identifier(uuid);
        if (options == null) {
            throw new IllegalArgumentException("Restart service options are required.");
        }
        return transport.postWithQuery(ServiceOperationResponse.class,
                Map.of("latest", Boolean.toString(options.latest())), "services", uuid, "restart");
    }

    @Override
    public ServiceOperationResponse delete(String uuid, DeleteServiceOptions options) {
        ServiceValidation.identifier(uuid);
        if (options == null) {
            throw new IllegalArgumentException("Delete service options are required.");
        }
        Map<String, String> query = Map.of(
                "delete_configurations", Boolean.toString(options.deleteConfigurations()),
                "delete_volumes", Boolean.toString(options.deleteVolumes()),
                "docker_cleanup", Boolean.toString(options.dockerCleanup()),
                "delete_connected_networks", Boolean.toString(options.deleteConnectedNetworks()),
                "delete_backups", Boolean.toString(options.deleteBackups()));
        return transport.deleteObject(ServiceOperationResponse.class, query, "services", uuid);
    }

    @Override
    public ServiceEnvironmentVariables environmentVariables() {
        return environmentVariables;
    }
}
