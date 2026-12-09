package dev.joaoqueiroz.coolify4j.internal.application;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.application.storage.ApplicationStorageList;
import dev.joaoqueiroz.coolify4j.resource.application.storage.ApplicationStorages;
import dev.joaoqueiroz.coolify4j.resource.application.storage.CreateFileStorageRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.CreatePersistentStorageRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.DeleteStorageBackupScheduleResponse;
import dev.joaoqueiroz.coolify4j.resource.application.storage.DeleteStorageResponse;
import dev.joaoqueiroz.coolify4j.resource.application.storage.FileMountMode;
import dev.joaoqueiroz.coolify4j.resource.application.storage.FileStorage;
import dev.joaoqueiroz.coolify4j.resource.application.storage.PersistentStorage;
import dev.joaoqueiroz.coolify4j.resource.application.storage.RunStorageBackupResponse;
import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageBackupSchedule;
import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageBackupScheduleRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.UpdateFileStorageRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.UpdatePersistentStorageRequest;

/**
 * Internal application storage operations; reuse shared transport and JSON handling.
 */
public final class DefaultApplicationStorages implements ApplicationStorages {
    private final ApiTransport transport;

    /**
     * Shares the existing client transport.
     *
     * @param transport shared transport
     */
    public DefaultApplicationStorages(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public ApplicationStorageList list(String applicationUuid) {
        validateIdentifier(applicationUuid);
        return transport.getObject(ApplicationStorageList.class, "applications", applicationUuid, "storages");
    }

    @Override
    public PersistentStorage createPersistent(String applicationUuid, CreatePersistentStorageRequest request) {
        validateIdentifier(applicationUuid);
        requireRequest(request);
        PersistentStorage storage = transport.postObject(PersistentStorage.class,
                Map.of("type", "persistent", "name", request.name(), "mount_path", request.mountPath()),
                "applications", applicationUuid, "storages");
        requireStorageEvidence(storage.uuid(), storage.id());
        return storage;
    }

    @Override
    public FileStorage createFile(String applicationUuid, CreateFileStorageRequest request) {
        validateIdentifier(applicationUuid);
        requireRequest(request);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "file");
        body.put("mount_path", request.mountPath());
        body.put("is_directory", request.mode() == FileMountMode.DIRECTORY);
        body.put("is_host_file", request.mode() == FileMountMode.HOST_FILE);
        if (request.fsPath() != null) {
            body.put("fs_path", request.fsPath());
        }
        if (request.hasContent()) {
            body.put("content", request.content());
        }
        FileStorage storage = transport.postObject(FileStorage.class, body,
                "applications", applicationUuid, "storages");
        requireStorageEvidence(storage.uuid(), storage.id());
        return storage;
    }

    @Override
    public PersistentStorage updatePersistent(String applicationUuid, UpdatePersistentStorageRequest request) {
        validateIdentifier(applicationUuid);
        requireRequest(request);
        Map<String, Object> body = StoragePayloads.selector("persistent", request.reference());
        if (request.name() != null) {
            body.put("name", request.name());
        }
        if (request.mountPath() != null) {
            body.put("mount_path", request.mountPath());
        }
        if (request.previewSuffixEnabled() != null) {
            body.put("is_preview_suffix_enabled", request.previewSuffixEnabled());
        }
        PersistentStorage storage = transport.patchObject(PersistentStorage.class, body, 200,
                "applications", applicationUuid, "storages");
        requireStorageEvidence(storage.uuid(), storage.id());
        return storage;
    }

    @Override
    public FileStorage updateFile(String applicationUuid, UpdateFileStorageRequest request) {
        validateIdentifier(applicationUuid);
        requireRequest(request);
        Map<String, Object> body = StoragePayloads.selector("file", request.reference());
        if (request.mountPath() != null) {
            body.put("mount_path", request.mountPath());
        }
        if (request.hasContent()) {
            body.put("content", request.content());
        }
        if (request.previewSuffixEnabled() != null) {
            body.put("is_preview_suffix_enabled", request.previewSuffixEnabled());
        }
        FileStorage storage = transport.patchObject(FileStorage.class, body, 200,
                "applications", applicationUuid, "storages");
        requireStorageEvidence(storage.uuid(), storage.id());
        return storage;
    }

    @Override
    public DeleteStorageResponse delete(String applicationUuid, String storageUuid) {
        validateIdentifiers(applicationUuid, storageUuid);
        return transport.deleteObject(DeleteStorageResponse.class,
                "applications", applicationUuid, "storages", storageUuid);
    }

    @Override
    public StorageBackupSchedule setBackupSchedule(String applicationUuid, String storageUuid,
                                                   StorageBackupScheduleRequest request) {
        validateIdentifiers(applicationUuid, storageUuid);
        requireRequest(request);
        return transport.putObject(StorageBackupSchedule.class, StoragePayloads.schedule(request),
                "applications", applicationUuid, "storages", storageUuid, "backups");
    }

    @Override
    public RunStorageBackupResponse runBackup(String applicationUuid, String storageUuid) {
        validateIdentifiers(applicationUuid, storageUuid);
        return transport.postObject(RunStorageBackupResponse.class, null, 200,
                "applications", applicationUuid, "storages", storageUuid, "backups", "run");
    }

    @Override
    public DeleteStorageBackupScheduleResponse deleteBackupScheduleAndArchives(String applicationUuid,
                                                                               String storageUuid) {
        validateIdentifiers(applicationUuid, storageUuid);
        return transport.deleteObject(DeleteStorageBackupScheduleResponse.class,
                "applications", applicationUuid, "storages", storageUuid, "backups");
    }

    private static void requireStorageEvidence(String uuid, Long id) {
        if ((uuid == null || uuid.isBlank()) && (id == null || id < 1)) {
            throw new CoolifySerializationException();
        }
    }

    private static void requireRequest(Object request) {
        if (request == null) {
            throw new IllegalArgumentException("Storage request is required.");
        }
    }

    private static void validateIdentifiers(String applicationUuid, String storageUuid) {
        validateIdentifier(applicationUuid);
        validateIdentifier(storageUuid);
    }

    private static void validateIdentifier(String uuid) {
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException(
                    "Application/storage identifier must be nonblank without whitespace, controls or dot segments.");
        }
    }
}
