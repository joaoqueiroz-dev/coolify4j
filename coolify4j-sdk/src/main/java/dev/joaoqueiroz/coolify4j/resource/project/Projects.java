package dev.joaoqueiroz.coolify4j.resource.project;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;

/** Synchronous, thread-safe access to projects visible to the configured token. */
public interface Projects {
    /**
     * Lists projects using {@code GET /api/v1/projects}.
     * The token requires read permission; server-side access restrictions apply.
     *
     * @return an immutable list, empty only when the server returns an empty array
     * @throws CoolifyException if HTTP execution or response decoding fails
     */
    List<Project> list();
}
