package dev.joaoqueiroz.coolify4j.resource.application.storage;

import java.util.List;

/**
 * Separate immutable volume and file lists, preserving the actual response envelope.
 *
 * @param persistentStorages required persistent-volume list
 * @param fileStorages       required file/directory list
 */
public record ApplicationStorageList(List<PersistentStorage> persistentStorages, List<FileStorage> fileStorages) {
    /**
     * Validates lists and snapshots their contents.
     *
     * @param persistentStorages required list without null entries
     * @param fileStorages       required list without null entries
     */
    public ApplicationStorageList {
        if (persistentStorages == null || fileStorages == null
                || persistentStorages.stream().anyMatch(java.util.Objects::isNull)
                || fileStorages.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Storage response must contain both lists without null entries.");
        }
        persistentStorages = List.copyOf(persistentStorages);
        fileStorages = List.copyOf(fileStorages);
    }

    @Override
    public String toString() {
        return "ApplicationStorageList[content=redacted]";
    }
}
