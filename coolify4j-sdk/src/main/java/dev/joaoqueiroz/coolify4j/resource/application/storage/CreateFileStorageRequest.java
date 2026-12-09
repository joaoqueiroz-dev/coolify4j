package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Immutable file/directory creation request. Host filesystem validation remains
 * server-side; the SDK does not read files or resolve paths on the caller's machine.
 */
public final class CreateFileStorageRequest {
    private final FileMountMode mode;
    private final String mountPath;
    private final String fsPath;
    private final boolean hasContent;
    private final String content;

    private CreateFileStorageRequest(Builder builder) {
        if (builder.mode == null) {
            throw new IllegalArgumentException("File mount mode is required.");
        }
        StorageValidation.requiredText(builder.mountPath);
        if (builder.mode != FileMountMode.MANAGED_FILE) {
            StorageValidation.requiredText(builder.fsPath);
            if (builder.hasContent) {
                throw new IllegalArgumentException("Only managed file mounts accept content.");
            }
        }
        if (builder.fsPath != null) {
            StorageValidation.requiredText(builder.fsPath);
        }
        mode = builder.mode;
        mountPath = builder.mountPath;
        fsPath = builder.fsPath;
        hasContent = builder.hasContent;
        content = builder.content;
    }

    /**
     * Creates a mutable builder.
     *
     * @param mode      explicit mount mode
     * @param mountPath container path
     * @return new builder
     */
    public static Builder builder(FileMountMode mode, String mountPath) {
        return new Builder(mode, mountPath);
    }

    /**
     * {@return mount mode}
     */
    public FileMountMode mode() {
        return mode;
    }

    /**
     * {@return container path}
     */
    public String mountPath() {
        return mountPath;
    }

    /**
     * {@return optional host path}
     */
    public String fsPath() {
        return fsPath;
    }

    /**
     * {@return whether content was supplied, including null}
     */
    public boolean hasContent() {
        return hasContent;
    }

    /**
     * {@return sensitive supplied content; null can also mean omission}
     */
    public String content() {
        return content;
    }

    @Override
    public String toString() {
        return "CreateFileStorageRequest[content=redacted]";
    }

    /**
     * Mutable, non-thread-safe file creation builder.
     */
    public static final class Builder {
        private final FileMountMode mode;
        private final String mountPath;
        private String fsPath;
        private boolean hasContent;
        private String content;

        private Builder(FileMountMode mode, String mountPath) {
            this.mode = mode;
            this.mountPath = mountPath;
        }

        /**
         * Supplies a host path unchanged.
         *
         * @param fsPath host path; required for directories and host files
         * @return this builder
         */
        public Builder fsPath(String fsPath) {
            this.fsPath = fsPath;
            return this;
        }

        /**
         * Supplies managed-file content, which can trigger remote writes.
         *
         * @param content sensitive content, including null/empty
         * @return this builder
         */
        public Builder content(String content) {
            this.hasContent = true;
            this.content = content;
            return this;
        }

        /**
         * Validates required mode/path combinations.
         *
         * @return immutable request
         */
        public CreateFileStorageRequest build() {
            return new CreateFileStorageRequest(this);
        }

        @Override
        public String toString() {
            return "CreateFileStorageRequest.Builder[content=redacted]";
        }
    }
}
