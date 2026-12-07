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
}
