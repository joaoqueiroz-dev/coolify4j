package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Immutable persistent-volume metadata; missing fields remain null.
 *
 * @param id                     database ID
 * @param uuid                   opaque UUID
 * @param name                   server-normalized volume name
 * @param mountPath              container path
 * @param hostPath               optional host path metadata
 * @param isPreviewSuffixEnabled preview suffix flag
 */
public record PersistentStorage(Long id, String uuid, String name, String mountPath,
                                String hostPath, Boolean isPreviewSuffixEnabled) {
    @Override
    public String toString() {
        return "PersistentStorage[content=redacted]";
    }
}
