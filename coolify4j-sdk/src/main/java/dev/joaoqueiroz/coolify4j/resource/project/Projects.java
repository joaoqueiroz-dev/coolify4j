package dev.joaoqueiroz.coolify4j.resource.project;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;

/**
 * Synchronous, thread-safe access to projects visible to the configured token.
 */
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
     * @throws CoolifyException         if execution or decoding fails; HTTP 404 is an HTTP error,
     *                                  not a null result
     */
    Project get(String uuid);

    /**
     * Creates a project using POST. Requires write permission. The server also
     * creates default project settings and a production environment.
     *
     * @param request required project name and optional description
     * @return the created identifier, not a complete project
     * @throws IllegalArgumentException if the request is null
     * @throws CoolifyException         if execution or decoding fails
     */
    CreateProjectResponse create(CreateProjectRequest request);

    /**
     * Updates only supplied fields using PATCH. Requires write permission.
     * No SDK retries are performed; a timeout does not prove the update failed.
     *
     * @param uuid    opaque project identifier, validated as in {@link #get(String)}
     * @param request fields to change, including explicit null values when supplied
     * @return updated identifier, name, and description
     * @throws IllegalArgumentException if the identifier or request is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    UpdateProjectResponse update(String uuid, UpdateProjectRequest request);

    /**
     * Deletes a project using DELETE. Requires delete permission. The server
     * refuses projects containing resources; successful deletion also removes
     * environments, project settings, and shared project variables. No SDK retries
     * are performed. A timeout does not prove that deletion failed.
     *
     * @param uuid opaque project identifier, validated as in {@link #get(String)}
     * @return the server's deletion acknowledgement
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DeleteProjectResponse delete(String uuid);
}
