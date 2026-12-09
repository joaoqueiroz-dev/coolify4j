package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Thread-safe, application-scoped storage and backup operations sharing transport.
 * No SDK retries, remote path resolution, cleanup orchestration or polling is performed.
 * HTTP/connection/serialization failures use the common Coolify exceptions.
 */
public interface ApplicationStorages {
    /**
     * Lists persistent and file/directory storages; requires read.
     *
     * @param applicationUuid opaque application UUID
     * @return immutable separate lists; file content may be hidden
     */
    ApplicationStorageList list(String applicationUuid);

    /**
     * Registers a persistent volume; requires write and update policy.
     *
     * @param applicationUuid application UUID
     * @param request         nonnull creation input
     * @return metadata (201), not proof of mounted storage
     */
    PersistentStorage createPersistent(String applicationUuid, CreatePersistentStorageRequest request);

    /**
     * Registers a managed file, host file or directory. Content/outside host paths
     * can additionally require deploy; host checks/writes occur server-side.
     *
     * @param applicationUuid application UUID
     * @param request         nonnull typed mode/input
     * @return metadata (201)
     */
    FileStorage createFile(String applicationUuid, CreateFileStorageRequest request);

    /**
     * Updates a volume by UUID or numeric ID in the PATCH body.
     *
     * @param applicationUuid application UUID
     * @param request         nonempty partial update
     * @return metadata (200)
     */
    PersistentStorage updatePersistent(String applicationUuid, UpdatePersistentStorageRequest request);

    /**
     * Updates file mount/content/suffix fields. Changed content can be written
     * asynchronously; acknowledgement is not proof of remote write completion.
     *
     * @param applicationUuid application UUID
     * @param request         nonempty partial update
     * @return metadata (200), content may be hidden
     */
    FileStorage updateFile(String applicationUuid, UpdateFileStorageRequest request);

    /**
     * Deletes an editable storage. Managed file data can be removed from the server;
     * outside paths are protected upstream. No dry run or detach orchestration is provided.
     * Existing backup schedules or read-only definitions can prevent deletion.
     *
     * @param applicationUuid application UUID
     * @param storageUuid     storage UUID
     * @return deletion acknowledgement
     */
    DeleteStorageResponse delete(String applicationUuid, String storageUuid);

    /**
     * Creates/replaces a schedule for a volume or directory (200/201).
     * Omitted options follow replacement defaults; S3 credentials/policy stay upstream.
     * stopDuringBackup additionally requires deploy and can stop containers.
     *
     * @param applicationUuid application UUID
     * @param storageUuid     volume/directory UUID
     * @param request         nonnull replacement configuration
     * @return immutable schedule acknowledgement
     */
    StorageBackupSchedule setBackupSchedule(String applicationUuid, String storageUuid,
                                            StorageBackupScheduleRequest request);

    /**
     * Queues a backup using an existing schedule, requiring write and deploy.
     *
     * @param applicationUuid application UUID
     * @param storageUuid     volume/directory UUID
     * @return queued acknowledgement identifying the schedule
     */
    RunStorageBackupResponse runBackup(String applicationUuid, String storageUuid);

    /**
     * Deletes the schedule AND its local/S3 archives; no preserve-archives option
     * exists on this endpoint. Queued/running/recovery work can produce HTTP 409.
     *
     * @param applicationUuid application UUID
     * @param storageUuid     volume/directory UUID
     * @return destructive-operation acknowledgement
     */
    DeleteStorageBackupScheduleResponse deleteBackupScheduleAndArchives(String applicationUuid, String storageUuid);
}
