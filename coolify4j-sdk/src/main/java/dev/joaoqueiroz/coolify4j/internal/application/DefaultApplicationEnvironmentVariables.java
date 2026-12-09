package dev.joaoqueiroz.coolify4j.internal.application;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.ApplicationEnvironmentVariable;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.ApplicationEnvironmentVariables;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.CreateEnvironmentVariableResponse;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.DeleteEnvironmentVariableResponse;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.EnvironmentVariableRequest;

/**
 * Internal application variable implementation sharing transport and serialization policies.
 */
public final class DefaultApplicationEnvironmentVariables implements ApplicationEnvironmentVariables {
    private final ApiTransport transport;

    /**
     * Creates operations sharing the existing transport.
     *
     * @param transport shared transport
     */
    public DefaultApplicationEnvironmentVariables(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<ApplicationEnvironmentVariable> list(String applicationUuid) {
        validate(applicationUuid);
        return transport.getList(ApplicationEnvironmentVariable.class, "applications", applicationUuid, "envs");
    }

    @Override
    public CreateEnvironmentVariableResponse create(String applicationUuid, EnvironmentVariableRequest request) {
        validate(applicationUuid);
        return transport.postObject(CreateEnvironmentVariableResponse.class, payload(request),
                "applications", applicationUuid, "envs");
    }

    @Override
    public ApplicationEnvironmentVariable update(String applicationUuid, EnvironmentVariableRequest request) {
        validate(applicationUuid);
        ApplicationEnvironmentVariable result = transport.patchObject(ApplicationEnvironmentVariable.class,
                payload(request),
                "applications", applicationUuid, "envs");
        requireAcknowledgement(result);
        return result;
    }

    @Override
    public List<ApplicationEnvironmentVariable> upsertAll(String applicationUuid,
                                                          List<EnvironmentVariableRequest> requests) {
        validate(applicationUuid);
        if (requests == null || requests.isEmpty() || requests.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("A nonempty variable batch without null entries is required.");
        }
        List<EnvironmentVariableRequest> snapshot = List.copyOf(requests);
        List<ApplicationEnvironmentVariable> result = transport.patchList(ApplicationEnvironmentVariable.class,
                Map.of("data", snapshot.stream().map(DefaultApplicationEnvironmentVariables::payload).toList()),
                201, "applications", applicationUuid, "envs", "bulk");
        if (result.isEmpty()) {
            throw new CoolifySerializationException();
        }
        result.forEach(DefaultApplicationEnvironmentVariables::requireAcknowledgement);
        return result;
    }

    @Override
    public DeleteEnvironmentVariableResponse delete(String applicationUuid, String variableUuid) {
        validate(applicationUuid);
        validate(variableUuid);
        return transport.deleteObject(DeleteEnvironmentVariableResponse.class,
                "applications", applicationUuid, "envs", variableUuid);
    }

    private static Map<String, Object> payload(EnvironmentVariableRequest r) {
        if (r == null) {
            throw new IllegalArgumentException("Environment variable request is required.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("key", r.key());
        body.put("is_preview", r.preview());
        if (r.hasValue()) {
            body.put("value", r.value());
        }
        if (r.hasComment()) {
            body.put("comment", r.comment());
        }
        if (r.literal() != null) {
            body.put("is_literal", r.literal());
        }
        if (r.multiline() != null) {
            body.put("is_multiline", r.multiline());
        }
        if (r.shownOnce() != null) {
            body.put("is_shown_once", r.shownOnce());
        }
        if (r.runtime() != null) {
            body.put("is_runtime", r.runtime());
        }
        if (r.buildtime() != null) {
            body.put("is_buildtime", r.buildtime());
        }
        return body;
    }

    private static void requireAcknowledgement(ApplicationEnvironmentVariable variable) {
        if (variable.uuid() == null || variable.uuid().isBlank()) {
            throw new CoolifySerializationException();
        }
    }

    private static void validate(String uuid) {
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c)
                || Character.isISOControl(c))) {
            throw new IllegalArgumentException("Application/variable identifier must be nonblank without whitespace, " +
                    "controls or dot segments.");
        }
    }
}
