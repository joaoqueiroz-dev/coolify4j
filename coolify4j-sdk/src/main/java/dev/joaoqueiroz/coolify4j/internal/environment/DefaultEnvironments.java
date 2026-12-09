package dev.joaoqueiroz.coolify4j.internal.environment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.environment.CreateEnvironmentRequest;
import dev.joaoqueiroz.coolify4j.resource.environment.CreateEnvironmentResponse;
import dev.joaoqueiroz.coolify4j.resource.environment.DeleteEnvironmentResponse;
import dev.joaoqueiroz.coolify4j.resource.environment.Environment;
import dev.joaoqueiroz.coolify4j.resource.environment.Environments;
import dev.joaoqueiroz.coolify4j.resource.environment.UpdateEnvironmentRequest;
import dev.joaoqueiroz.coolify4j.resource.environment.UpdateEnvironmentResponse;

/**
 * Internal environment implementation; not a supported public SDK contract.
 */
public final class DefaultEnvironments implements Environments {
    private final ApiTransport transport;

    /**
     * Creates environment operations sharing the client's transport.
     *
     * @param transport shared transport
     */
    public DefaultEnvironments(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<Environment> list(String projectUuid) {
        validateProject(projectUuid);
        return transport.getList(Environment.class, "projects", projectUuid, "environments");
    }

    @Override
    public Environment get(String projectUuid, String nameOrUuid) {
        validateProject(projectUuid);
        validateEnvironment(nameOrUuid);
        return transport.getObject(Environment.class, "projects", projectUuid, nameOrUuid);
    }

    @Override
    public CreateEnvironmentResponse create(String projectUuid, CreateEnvironmentRequest request) {
        validateProject(projectUuid);
        if (request == null) {
            throw new IllegalArgumentException("Create environment request is required.");
        }
        return transport.postObject(CreateEnvironmentResponse.class, Map.of("name", request.name()),
                "projects", projectUuid, "environments");
    }

    @Override
    public UpdateEnvironmentResponse update(String projectUuid, String nameOrUuid, UpdateEnvironmentRequest request) {
        validateProject(projectUuid);
        validateEnvironment(nameOrUuid);
        if (request == null) {
            throw new IllegalArgumentException("Update environment request is required.");
        }
        Map<String, String> body = new LinkedHashMap<>();
        if (request.hasName()) {
            body.put("name", request.name());
        }
        if (request.hasDescription()) {
            body.put("description", request.description());
        }
        return transport.patchObject(UpdateEnvironmentResponse.class, body, 200,
                "projects", projectUuid, "environments", nameOrUuid);
    }

    @Override
    public DeleteEnvironmentResponse delete(String projectUuid, String nameOrUuid) {
        validateProject(projectUuid);
        validateEnvironment(nameOrUuid);
        return transport.deleteObject(DeleteEnvironmentResponse.class,
                "projects", projectUuid, "environments", nameOrUuid);
    }

    private static void validateProject(String value) {
        if (invalidPathValue(value) || value.codePoints().anyMatch(character ->
                Character.isWhitespace(character) || Character.isSpaceChar(character))) {
            throw new IllegalArgumentException("Project identifier must be nonblank and cannot contain whitespace, " +
                    "controls, or dot segments.");
        }
    }

    private static void validateEnvironment(String value) {
        if (invalidPathValue(value)) {
            throw new IllegalArgumentException("Environment name or identifier must be nonblank without controls or " +
                    "dot segments.");
        }
    }

    private static boolean invalidPathValue(String value) {
        return value == null || value.isBlank() || value.equals(".") || value.equals("..")
                || value.codePoints().allMatch(character -> Character.isWhitespace(character) || Character.isSpaceChar(character))
                || value.codePoints().anyMatch(Character::isISOControl);
    }
}
