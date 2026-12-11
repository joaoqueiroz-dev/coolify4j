package dev.joaoqueiroz.coolify4j.internal.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.service.ServiceOperationResponse;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariable;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariableRequest;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariables;

final class DefaultServiceEnvironmentVariables implements ServiceEnvironmentVariables {
    private final ApiTransport transport;

    DefaultServiceEnvironmentVariables(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<ServiceEnvironmentVariable> list(String serviceUuid) {
        ServiceValidation.identifier(serviceUuid);
        return transport.getList(ServiceEnvironmentVariable.class, "services", serviceUuid, "envs");
    }

    @Override
    public ServiceEnvironmentVariable create(String serviceUuid, ServiceEnvironmentVariableRequest request) {
        ServiceValidation.identifier(serviceUuid);
        ServiceEnvironmentVariable result = transport.postObject(ServiceEnvironmentVariable.class,
                ServicePayloads.variable(request), 201, "services", serviceUuid, "envs");
        requireAcknowledgement(result);
        return result;
    }

    @Override
    public ServiceEnvironmentVariable update(String serviceUuid, ServiceEnvironmentVariableRequest request) {
        ServiceValidation.identifier(serviceUuid);
        ServiceEnvironmentVariable result = transport.patchObject(ServiceEnvironmentVariable.class,
                ServicePayloads.variable(request), 201, "services", serviceUuid, "envs");
        requireAcknowledgement(result);
        return result;
    }

    @Override
    public List<ServiceEnvironmentVariable> upsertAll(String serviceUuid,
                                                      List<ServiceEnvironmentVariableRequest> requests) {
        ServiceValidation.identifier(serviceUuid);
        if (requests == null || requests.isEmpty() || requests.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("A nonempty service variable batch without null entries is required.");
        }
        List<ServiceEnvironmentVariableRequest> snapshot = List.copyOf(requests);
        List<ServiceEnvironmentVariable> result = transport.patchList(ServiceEnvironmentVariable.class,
                Map.of("data", snapshot.stream().map(ServicePayloads::variable).toList()),
                201, "services", serviceUuid, "envs", "bulk");
        if (result.isEmpty()) {
            throw new CoolifySerializationException();
        }
        result.forEach(DefaultServiceEnvironmentVariables::requireAcknowledgement);
        return result;
    }

    @Override
    public ServiceOperationResponse delete(String serviceUuid, String variableUuid) {
        ServiceValidation.identifier(serviceUuid);
        ServiceValidation.identifier(variableUuid);
        return transport.deleteObject(ServiceOperationResponse.class, "services", serviceUuid, "envs", variableUuid);
    }

    private static void requireAcknowledgement(ServiceEnvironmentVariable variable) {
        if (variable.uuid() == null || variable.uuid().isBlank()) {
            throw new CoolifySerializationException();
        }
    }
}
