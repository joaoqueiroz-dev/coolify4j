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

    /**
     * Gets project metadata using {@code GET /api/v1/projects/{uuid}}.
     * Additional response properties, including nested environments, are ignored.
     *
     * @param uuid opaque project identifier, not necessarily an RFC 4122 UUID;
     *             must not be null, blank, a dot segment, or contain whitespace or controls
     * @return immutable project metadata
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException if execution or decoding fails; HTTP 404 is an HTTP error,
     *                         not a null result
     */
    Project get(String uuid);
}
