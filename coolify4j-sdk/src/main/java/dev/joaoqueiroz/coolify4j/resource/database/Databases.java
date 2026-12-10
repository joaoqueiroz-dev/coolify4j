package dev.joaoqueiroz.coolify4j.resource.database;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyException;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackups;

/**
 * Synchronous, thread-safe standalone database operations sharing the client
 * transport. Reads require read, creation requires write, lifecycle requires
 * deploy and deletion requires delete plus resource policies. No SDK retries or
 * polling are added; acknowledgements do not establish remote completion.
 */
public interface Databases {
    /**
     * Lists token-visible databases using GET /databases.
     *
     * @return immutable metadata, possibly an empty server array
     * @throws CoolifyException if execution or response decoding fails
     */
    List<Database> list();

    /**
     * Gets one resource using GET /databases/{uuid}. Secrets remain null when hidden.
     *
     * @param uuid nonblank identifier without whitespace, controls or dot segments
     * @return immutable metadata; 404 is an error, never null
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or response decoding fails
     */
    Database get(String uuid);

    /**
     * Creates one of the eight typed engines. Default requests explicitly disable
     * public access and instant deployment. Enabling instant deployment also
     * requires deploy permission. Placement and image/engine validation are server-side.
     *
     * @param request required immutable placement and engine options
     * @return created UUID and permitted connection URLs, not deployment completion
     * @throws IllegalArgumentException if the request is null
     * @throws CoolifyException         if execution or acknowledgement decoding fails
     */
    CreateDatabaseResponse create(CreateDatabaseRequest request);

    /**
     * Queues a database start using bodyless POST /databases/{uuid}/start.
     *
     * @param uuid database identifier, validated as in get
     * @return queued-work acknowledgement
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or acknowledgement decoding fails
     */
    DatabaseOperationResponse start(String uuid);

    /**
     * Queues a stop with Docker cleanup explicitly disabled.
     *
     * @param uuid database identifier, validated as in get
     * @return queued-work acknowledgement
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or acknowledgement decoding fails
     */
    DatabaseOperationResponse stop(String uuid);

    /**
     * Queues a stop with an explicit conditional Docker cleanup choice.
     *
     * @param uuid    database identifier
     * @param options required cleanup choice
     * @return queued-work acknowledgement
     * @throws IllegalArgumentException if the identifier or options are invalid
     * @throws CoolifyException         if execution or acknowledgement decoding fails
     */
    DatabaseOperationResponse stop(String uuid, StopDatabaseOptions options);

    /**
     * Queues a restart using bodyless POST /databases/{uuid}/restart.
     *
     * @param uuid database identifier
     * @return queued-work acknowledgement, not readiness
     * @throws IllegalArgumentException if the identifier is invalid
     * @throws CoolifyException         if execution or acknowledgement decoding fails
     */
    DatabaseOperationResponse restart(String uuid);

    /**
     * Deletes the database record and queues remote cleanup. All five cleanup
     * flags are explicitly sent. Even all-false options delete the record.
     *
     * @param uuid    database identifier
     * @param options required explicit cleanup choices
     * @return acknowledgement, not proof of completed cleanup
     * @throws IllegalArgumentException if the identifier or options are invalid
     * @throws CoolifyException         if execution or acknowledgement decoding fails
     */
    DatabaseOperationResponse delete(String uuid, DeleteDatabaseOptions options);

    /**
     * {@return thread-safe native database backup operations sharing this transport}
     */
    DatabaseBackups backups();
}
