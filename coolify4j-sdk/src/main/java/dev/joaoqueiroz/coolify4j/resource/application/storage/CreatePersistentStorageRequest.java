package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Registers a named persistent volume; server naming/path rules remain authoritative.
 *
 * @param name      required name, prefixed by the application UUID upstream
 * @param mountPath required container mount path
 */
public record CreatePersistentStorageRequest(String name, String mountPath) {
    /**
     * Validates required input without trimming it.
     *
     * @param name      nonblank name
     * @param mountPath nonblank path
     */
    public CreatePersistentStorageRequest {
        StorageValidation.requiredText(name);
        StorageValidation.requiredText(mountPath);
    }

    @Override
    public String toString() {
        return "CreatePersistentStorageRequest[content=redacted]";
    }
}
