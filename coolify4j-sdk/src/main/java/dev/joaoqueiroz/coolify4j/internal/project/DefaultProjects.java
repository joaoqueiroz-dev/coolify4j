package dev.joaoqueiroz.coolify4j.internal.project;

import java.util.List;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.project.Project;
import dev.joaoqueiroz.coolify4j.resource.project.Projects;

/** Internal project implementation; not a supported public SDK contract. */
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
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(character -> Character.isWhitespace(character)
                        || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Project identifier must be nonblank and cannot contain whitespace, controls, or dot segments.");
        }
        return transport.getObject(Project.class, "projects", uuid);
    }
}
