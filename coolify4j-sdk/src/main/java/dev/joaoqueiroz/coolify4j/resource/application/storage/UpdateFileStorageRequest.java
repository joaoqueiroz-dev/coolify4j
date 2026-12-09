package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Immutable partial file storage update with an explicit selector.
 * Read-only upstream storages permit only preview suffix changes.
 */
public final class UpdateFileStorageRequest {
    private final StorageReference reference;
    private final String mountPath;
    private final Boolean previewSuffixEnabled;
    private final String content;
    private final boolean hasContent;

    private UpdateFileStorageRequest(Builder builder) {
        if (builder.reference == null) {
            throw new IllegalArgumentException("Storage reference is required.");
        }
        if (builder.mountPath == null && builder.previewSuffixEnabled == null && !builder.hasContent) {
            throw new IllegalArgumentException("At least one storage update field is required.");
        }
        if (builder.mountPath != null) {
            StorageValidation.requiredText(builder.mountPath);
        }
        reference = builder.reference;
        mountPath = builder.mountPath;
        previewSuffixEnabled = builder.previewSuffixEnabled;
        content = builder.content;
        hasContent = builder.hasContent;
    }

    /**
     * Creates a mutable update builder.
     *
     * @param reference UUID or numeric-ID selector
     * @return new builder
     */
    public static Builder builder(StorageReference reference) {
        return new Builder(reference);
    }

    /**
     * {@return explicit selector}
     */
    public StorageReference reference() {
        return reference;
    }

    /**
     * {@return supplied mountPath, or null when omitted}
     */
    public String mountPath() {
        return mountPath;
    }

    /**
     * {@return supplied previewSuffixEnabled, or null when omitted}
     */
    public Boolean previewSuffixEnabled() {
        return previewSuffixEnabled;
    }

    /**
     * {@return supplied content; sensitive null can be explicit}
     */
    public String content() {
        return content;
    }

    /**
     * {@return whether content was supplied, including null}
     */
    public boolean hasContent() {
        return hasContent;
    }

    @Override
    public String toString() {
        return "UpdateFileStorageRequest[content=redacted]";
    }

    /**
     * Mutable, non-thread-safe partial update builder.
     */
    public static final class Builder {
        private final StorageReference reference;
        private String mountPath;
        private Boolean previewSuffixEnabled;
        private String content;
        private boolean hasContent;

        private Builder(StorageReference reference) {
            this.reference = reference;
        }

        /**
         * Supplies mountPath; server validation and normalization apply.
         *
         * @param mountPath nonblank value
         * @return this builder
         */
        public Builder mountPath(String mountPath) {
            this.mountPath = mountPath;
            return this;
        }

        /**
         * Supplies previewSuffixEnabled; server validation and normalization apply.
         *
         * @param previewSuffixEnabled explicit flag
         * @return this builder
         */
        public Builder previewSuffixEnabled(boolean previewSuffixEnabled) {
            this.previewSuffixEnabled = previewSuffixEnabled;
            return this;
        }

        /**
         * Supplies content; server validation and normalization apply.
         *
         * @param content sensitive content, including explicit null
         * @return this builder
         */
        public Builder content(String content) {
            this.hasContent = true;
            this.content = content;
            return this;
        }

        /**
         * {@return immutable validated update}
         */
        public UpdateFileStorageRequest build() {
            return new UpdateFileStorageRequest(this);
        }

        @Override
        public String toString() {
            return "UpdateFileStorageRequest.Builder[content=redacted]";
        }
    }
}
