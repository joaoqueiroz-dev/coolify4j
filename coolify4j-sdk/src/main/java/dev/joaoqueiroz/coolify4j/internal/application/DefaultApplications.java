package dev.joaoqueiroz.coolify4j.internal.application;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.internal.log.RuntimeLogQueries;
import dev.joaoqueiroz.coolify4j.resource.application.Application;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationConfiguration;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationDeploymentResponse;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationLogOptions;
import dev.joaoqueiroz.coolify4j.resource.application.Applications;
import dev.joaoqueiroz.coolify4j.resource.application.CreateApplicationRequest;
import dev.joaoqueiroz.coolify4j.resource.application.CreateApplicationResponse;
import dev.joaoqueiroz.coolify4j.resource.application.DeleteApplicationOptions;
import dev.joaoqueiroz.coolify4j.resource.application.DeleteApplicationResponse;
import dev.joaoqueiroz.coolify4j.resource.application.StartApplicationOptions;
import dev.joaoqueiroz.coolify4j.resource.application.StopApplicationOptions;
import dev.joaoqueiroz.coolify4j.resource.application.StopApplicationResponse;
import dev.joaoqueiroz.coolify4j.resource.application.UpdateApplicationResponse;
import dev.joaoqueiroz.coolify4j.resource.application.destination.ApplicationDestinations;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.ApplicationEnvironmentVariables;
import dev.joaoqueiroz.coolify4j.resource.application.preview.ApplicationPreviews;
import dev.joaoqueiroz.coolify4j.resource.application.storage.ApplicationStorages;
import dev.joaoqueiroz.coolify4j.resource.application.tag.ApplicationTags;
import dev.joaoqueiroz.coolify4j.resource.log.RuntimeLogs;

/**
 * Internal application implementation; excluded from the supported public contract.
 */
public final class DefaultApplications implements Applications {
    private final ApiTransport transport;
    private final ApplicationDestinations destinations;
    private final ApplicationPreviews previews;
    private final ApplicationTags tags;
    private final ApplicationStorages storages;
    private final ApplicationEnvironmentVariables environmentVariables;

    /**
     * Reuses the client transport.
     *
     * @param transport shared transport
     */
    public DefaultApplications(ApiTransport transport) {
        this.transport = transport;
        this.destinations = new DefaultApplicationDestinations(transport);
        this.previews = new DefaultApplicationPreviews(transport);
        this.tags = new DefaultApplicationTags(transport);
        this.storages = new DefaultApplicationStorages(transport);
        this.environmentVariables = new DefaultApplicationEnvironmentVariables(transport);
    }

    @Override
    public ApplicationDestinations destinations() {
        return destinations;
    }

    @Override
    public ApplicationPreviews previews() {
        return previews;
    }

    @Override
    public ApplicationTags tags() {
        return tags;
    }

    @Override
    public ApplicationStorages storages() {
        return storages;
    }

    @Override
    public ApplicationEnvironmentVariables environmentVariables() {
        return environmentVariables;
    }

    @Override
    public List<Application> list() {
        return transport.getList(Application.class, "applications");
    }

    @Override
    public List<Application> listByTag(String tag) {
        if (tag == null || tag.isBlank() || tag.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Application tag must be nonblank without controls.");
        }
        return transport.getList(Application.class, Map.of("tag", tag), "applications");
    }

    @Override
    public Application get(String uuid) {
        validate(uuid);
        return transport.getObject(Application.class, "applications", uuid);
    }

    @Override
    public RuntimeLogs logs(String uuid) {
        return logs(uuid, ApplicationLogOptions.defaults());
    }

    @Override
    public RuntimeLogs logs(String uuid, ApplicationLogOptions options) {
        validate(uuid);
        return transport.getObject(RuntimeLogs.class, RuntimeLogQueries.application(options),
                "applications", uuid, "logs");
    }

    @Override
    public CreateApplicationResponse create(CreateApplicationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Create application request is required.");
        }
        Map<String, Object> body = ApplicationPayloads.configuration(request.configuration());
        body.put("project_uuid", request.projectUuid());
        body.put("server_uuid", request.serverUuid());
        if (request.environmentName() != null) {
            body.put("environment_name", request.environmentName());
        }
        if (request.environmentUuid() != null) {
            body.put("environment_uuid", request.environmentUuid());
        }
        if (request.destinationUuid() != null) {
            body.put("destination_uuid", request.destinationUuid());
        }
        body.putIfAbsent("instant_deploy", false);
        int alternateStatus = Boolean.TRUE.equals(request.configuration().instantDeploy()) ? 200 : 201;
        var response = transport.postResponse(CreateApplicationResponse.class, body, 201, alternateStatus,
                "applications", request.source().wireValue());
        if (response.status() == 201 && (response.value().uuid() == null || response.value().uuid().isBlank())
                || response.status() == 200 && (response.value().message() == null || response.value().message().isBlank())) {
            throw new CoolifySerializationException();
        }
        return response.value();
    }

    @Override
    public UpdateApplicationResponse update(String uuid, ApplicationConfiguration c) {
        validate(uuid);
        if (c == null || c.isEmpty()) {
            throw new IllegalArgumentException("A nonempty application update is required.");
        }
        if (c.hasPrivateKeyUuid() || c.hasTags() || c.hasAutogenerateDomain() || c.hasDockerComposeRaw()) {
            throw new IllegalArgumentException("Creation-only fields cannot be used in an application update.");
        }
        return transport.patchObject(UpdateApplicationResponse.class, ApplicationPayloads.configuration(c),
                200, "applications", uuid);
    }

    @Override
    public DeleteApplicationResponse delete(String uuid) {
        return delete(uuid, DeleteApplicationOptions.defaults());
    }

    @Override
    public DeleteApplicationResponse delete(String uuid, DeleteApplicationOptions o) {
        validate(uuid);
        if (o == null) {
            throw new IllegalArgumentException("Application deletion options are required.");
        }
        Map<String, String> query = new LinkedHashMap<>();
        query.put("delete_configurations", Boolean.toString(o.deleteConfigurations()));
        query.put("delete_volumes", Boolean.toString(o.deleteVolumes()));
        query.put("docker_cleanup", Boolean.toString(o.dockerCleanup()));
        query.put("delete_connected_networks", Boolean.toString(o.deleteConnectedNetworks()));
        query.put("delete_backups", Boolean.toString(o.deleteBackups()));
        return transport.deleteObject(DeleteApplicationResponse.class, query, "applications", uuid);
    }

    @Override
    public ApplicationDeploymentResponse start(String uuid) {
        return start(uuid, StartApplicationOptions.defaults());
    }

    @Override
    public ApplicationDeploymentResponse start(String uuid, StartApplicationOptions o) {
        validate(uuid);
        if (o == null) {
            throw new IllegalArgumentException("Application start options are required.");
        }
        return transport.postWithQuery(ApplicationDeploymentResponse.class,
                Map.of("force", Boolean.toString(o.force()), "instant_deploy", Boolean.toString(o.instantDeploy())),
                "applications", uuid, "start");
    }

    @Override
    public ApplicationDeploymentResponse restart(String uuid) {
        validate(uuid);
        return transport.postObject(ApplicationDeploymentResponse.class, null, 200, "applications", uuid, "restart");
    }

    @Override
    public StopApplicationResponse stop(String uuid) {
        return stop(uuid, StopApplicationOptions.defaults());
    }

    @Override
    public StopApplicationResponse stop(String uuid, StopApplicationOptions o) {
        validate(uuid);
        if (o == null) {
            throw new IllegalArgumentException("Application stop options are required.");
        }
        return transport.postWithQuery(StopApplicationResponse.class,
                Map.of("docker_cleanup", Boolean.toString(o.dockerCleanup())), "applications", uuid, "stop");
    }

    private static void validate(String uuid) {
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c)
                || Character.isISOControl(c))) {
            throw new IllegalArgumentException("Application identifier must be nonblank without whitespace, controls " +
                    "or dot segments.");
        }
    }
}
