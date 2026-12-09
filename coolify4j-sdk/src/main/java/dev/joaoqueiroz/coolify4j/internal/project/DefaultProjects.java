package dev.joaoqueiroz.coolify4j.internal.project;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.project.CreateProjectRequest;
import dev.joaoqueiroz.coolify4j.resource.project.CreateProjectResponse;
import dev.joaoqueiroz.coolify4j.resource.project.DeleteProjectResponse;
import dev.joaoqueiroz.coolify4j.resource.project.Project;
import dev.joaoqueiroz.coolify4j.resource.project.Projects;
import dev.joaoqueiroz.coolify4j.resource.project.UpdateProjectRequest;
import dev.joaoqueiroz.coolify4j.resource.project.UpdateProjectResponse;

/**
 * Internal project implementation; not a supported public SDK contract.
 */
public final class DefaultProjects implements Projects {
    private final ApiTransport transport;

    /**
     * Creates project operations sharing a transport.
     *
     * @param transport shared HTTP transport
     */
    public DefaultProjects(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<Project> list() {
        return transport.getList(Project.class, "projects");
    }

    @Override
    public Project get(String uuid) {
        validateIdentifier(uuid);
        return transport.getObject(Project.class, "projects", uuid);
    }

    @Override
    public CreateProjectResponse create(CreateProjectRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Create project request is required.");
        }
        Map<String, String> body = new LinkedHashMap<>();
        body.put("name", request.name());
        if (request.description() != null) {
            body.put("description", request.description());
        }
        return transport.postObject(CreateProjectResponse.class, body, "projects");
    }

    @Override
    public UpdateProjectResponse update(String uuid, UpdateProjectRequest request) {
        validateIdentifier(uuid);
        if (request == null) {
            throw new IllegalArgumentException("Update project request is required.");
        }
        Map<String, String> body = new LinkedHashMap<>();
        if (request.hasName()) {
            body.put("name", request.name());
        }
        if (request.hasDescription()) {
            body.put("description", request.description());
        }
        return transport.patchObject(UpdateProjectResponse.class, body, "projects", uuid);
    }

    @Override
    public DeleteProjectResponse delete(String uuid) {
        validateIdentifier(uuid);
        return transport.deleteObject(DeleteProjectResponse.class, "projects", uuid);
    }

    private static void validateIdentifier(String uuid) {
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Project identifier must be nonblank and cannot contain whitespace, " +
                    "controls, or dot segments.");
        }
    }
}
