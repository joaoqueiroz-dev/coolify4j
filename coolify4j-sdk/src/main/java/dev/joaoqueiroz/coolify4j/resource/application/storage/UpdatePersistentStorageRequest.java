package dev.joaoqueiroz.coolify4j.resource.application.storage;

/**
 * Immutable partial persistent storage update with an explicit selector.
 * Read-only upstream storages permit only preview suffix changes.
 */
public final class UpdatePersistentStorageRequest {
    private final StorageReference reference;
    private final String name;
    private final String mountPath;
    private final Boolean previewSuffixEnabled;

    private UpdatePersistentStorageRequest(Builder builder) {
        if (builder.reference == null) {
            throw new IllegalArgumentException("Storage reference is required.");
        }
        if (builder.name == null && builder.mountPath == null && builder.previewSuffixEnabled == null) {
            throw new IllegalArgumentException("At least one storage update field is required.");
        }
        if (builder.name != null) {
            StorageValidation.requiredText(builder.name);
        }
        if (builder.mountPath != null) {
            StorageValidation.requiredText(builder.mountPath);
        }
        reference = builder.reference;
        name = builder.name;
        mountPath = builder.mountPath;
        previewSuffixEnabled = builder.previewSuffixEnabled;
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
     * {@return supplied name, or null when omitted}
     */
    public String name() {
        return name;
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


    @Override
    public String toString() {
        return "UpdatePersistentStorageRequest[content=redacted]";
    }

    /**
     * Mutable, non-thread-safe partial update builder.
     */
    public static final class Builder {
        private final StorageReference reference;
        private String name;
        private String mountPath;
        private Boolean previewSuffixEnabled;

        private Builder(StorageReference reference) {
            this.reference = reference;
        }

        /**
         * Supplies name; server validation and normalization apply.
         *
         * @param name nonblank value
         * @return this builder
         */
        public Builder name(String name) {
            this.name = name;
            return this;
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
         * {@return immutable validated update}
         */
        public UpdatePersistentStorageRequest build() {
            return new UpdatePersistentStorageRequest(this);
        }

        @Override
        public String toString() {
            return "UpdatePersistentStorageRequest.Builder[content=redacted]";
        }
    }
}
