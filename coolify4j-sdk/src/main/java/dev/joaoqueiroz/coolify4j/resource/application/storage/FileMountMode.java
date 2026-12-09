package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Explicit supported file/directory creation modes.
 */
public enum FileMountMode {
    /**
     * Coolify-managed file, with optional content and host path.
     */
    MANAGED_FILE,
    /**
     * Existing host directory; host path required.
     */
    DIRECTORY,
    /**
     * External host file; host path required and managed content unsupported.
     */
    HOST_FILE
}
