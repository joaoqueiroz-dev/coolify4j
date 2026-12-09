package dev.joaoqueiroz.coolify4j.resource.environment;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;

/**
 * Synchronous, thread-safe environment operations within a project. Each project
 * identifier must be nonblank, without whitespace, controls, or dot segments.
 * Environment names/UUIDs may contain spaces, but cannot be blank, controls, or dot
 * segments. Values are encoded as single path segments without local normalization.
 */
public interface Environments {
    /**
     * Lists environment metadata using GET. Requires read permission.
     *
     * @param projectUuid opaque project identifier
     * @return immutable results, with descriptions absent from list responses
     * @throws IllegalArgumentException if the project identifier is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    List<Environment> list(String projectUuid);

    /**
     * Gets metadata using GET /projects/{projectUuid}/{nameOrUuid}. The server looks
     * up a name before trying UUID. For a name equal to the reserved route segment
     * environments, use its UUID instead. Nested resources are ignored.
     *
     * @param projectUuid opaque project identifier
     * @param nameOrUuid  exact name or opaque UUID; requires read permission
     * @return environment metadata
     * @throws IllegalArgumentException if a path value is invalid
     * @throws CoolifyException         if execution or decoding fails, including HTTP 404
     */
    Environment get(String projectUuid, String nameOrUuid);

    /**
     * Creates an environment using POST, requiring write permission.
     *
     * @param projectUuid opaque project identifier
     * @param request     required name; description is not accepted during creation
     * @return created UUID acknowledgement (HTTP 201)
     * @throws IllegalArgumentException if the path value or request is invalid
     * @throws CoolifyException         if execution or decoding fails, including HTTP 409
     */
    CreateEnvironmentResponse create(String projectUuid, CreateEnvironmentRequest request);

    /**
     * Updates only supplied name/description keys using PATCH. Requires write
     * permission. Omission preserves a field; explicit null is sent to the server.
     *
     * @param projectUuid opaque project identifier
     * @param nameOrUuid  existing exact name or UUID, not the new name
     * @param request     partial update; normalization is server-defined
     * @return updated UUID/name/description acknowledgement (HTTP 200)
     * @throws IllegalArgumentException if a path value or request is invalid
     * @throws CoolifyException         if execution or decoding fails, including HTTP 409
     */
    UpdateEnvironmentResponse update(String projectUuid, String nameOrUuid, UpdateEnvironmentRequest request);

    /**
     * Deletes an empty environment using DELETE; requires delete permission.
     * The server refuses environments containing resources and also removes shared
     * environment variables on successful deletion. No SDK retries are performed.
     *
     * @param projectUuid opaque project identifier
     * @param nameOrUuid  exact environment name or UUID
     * @return deletion acknowledgement
     * @throws IllegalArgumentException if a path value is invalid
     * @throws CoolifyException         if execution or decoding fails
     */
    DeleteEnvironmentResponse delete(String projectUuid, String nameOrUuid);
}
