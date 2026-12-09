package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Immutable file/directory metadata. Content is sensitive and may be hidden or a
 * server placeholder; explicit accessors are not safe to log.
 *
 * @param id                     database ID
 * @param uuid                   opaque UUID
 * @param fsPath                 host path
 * @param mountPath              container path
 * @param content                disclosed content or server placeholder; null when absent/redacted
 * @param isDirectory            directory mount flag
 * @param isHostFile             external host-file mount flag
 * @param isBasedOnGit           Git-managed flag
 * @param isPreviewSuffixEnabled preview suffix flag
 * @param isBinary               binary placeholder flag
 * @param isTooLarge             size placeholder flag
 */
public record FileStorage(Long id, String uuid, String fsPath, String mountPath, String content,
                          Boolean isDirectory, Boolean isHostFile, Boolean isBasedOnGit,
                          Boolean isPreviewSuffixEnabled, Boolean isBinary, Boolean isTooLarge) {
    @Override
    public String toString() {
        return "FileStorage[content=redacted]";
    }
}
