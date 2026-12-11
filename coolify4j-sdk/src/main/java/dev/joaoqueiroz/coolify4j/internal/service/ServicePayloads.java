package dev.joaoqueiroz.coolify4j.internal.service;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceRequest;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariableRequest;

final class ServicePayloads {
    private ServicePayloads() {
    }

    static Map<String, Object> create(CreateServiceRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfSupplied(body, "type", request.type());
        putIfSupplied(body, "docker_compose_raw", request.dockerComposeRaw());
        body.put("project_uuid", request.projectUuid());
        body.put("server_uuid", request.serverUuid());
        body.put("instant_deploy", request.instantDeploy());
        body.put("force_domain_override", request.forceDomainOverride());
        putIfSupplied(body, "environment_uuid", request.environmentUuid());
        putIfSupplied(body, "environment_name", request.environmentName());
        putIfSupplied(body, "destination_uuid", request.destinationUuid());
        putIfSupplied(body, "name", request.name());
        putIfSupplied(body, "description", request.description());
        putIfSupplied(body, "connect_to_docker_network", request.connectToDockerNetwork());
        putIfSupplied(body, "is_container_label_escape_enabled", request.containerLabelEscapeEnabled());
        putIfSupplied(body, "redact_all_env_values_in_logs", request.redactAllEnvValuesInLogs());
        putIfSupplied(body, "tags", request.tags());
        if (request.urls() != null) {
            body.put("urls", request.urls().stream()
                    .map(url -> Map.of("name", url.name(), "url", url.url())).toList());
        }
        return body;
    }

    static Map<String, Object> variable(ServiceEnvironmentVariableRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Service environment variable request is required.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("key", request.key());
        if (request.hasValue()) {
            body.put("value", request.value());
        }
        if (request.hasComment()) {
            body.put("comment", request.comment());
        }
        putIfSupplied(body, "is_literal", request.literal());
        putIfSupplied(body, "is_multiline", request.multiline());
        putIfSupplied(body, "is_shown_once", request.shownOnce());
        return body;
    }

    private static void putIfSupplied(Map<String, Object> body, String key, Object value) {
        if (value != null) {
            body.put(key, value);
        }
    }
}
