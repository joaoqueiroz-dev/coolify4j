package dev.joaoqueiroz.coolify4j.resource.privatekey;

/**
 * Immutable partial update. Unset fields are omitted. Description may be
 * explicitly null; supplied name and private material must be nonblank.
 */
public final class UpdatePrivateKeyRequest {
    private final boolean hasPrivateKey;
    private final String privateKey;
    private final boolean hasName;
    private final boolean hasDescription;
    private final String name;
    private final String description;

    private UpdatePrivateKeyRequest(Builder builder) {
        if (!builder.hasName && !builder.hasDescription && !builder.hasPrivateKey) {
            throw new IllegalArgumentException("At least one private key update field is required.");
        }
        if (builder.hasPrivateKey && (builder.privateKey == null || builder.privateKey.isBlank())) {
            throw new IllegalArgumentException("Private key material must be nonblank.");
        }
        if (builder.hasName && (builder.name == null || builder.name.isBlank())) {
            throw new IllegalArgumentException("Private key name must be nonblank.");
        }
        this.privateKey = builder.privateKey;
        this.hasPrivateKey = builder.hasPrivateKey;
        this.hasName = builder.hasName;
        this.hasDescription = builder.hasDescription;
        this.name = builder.name;
        this.description = builder.description;
    }

    /**
     * {@return whether private material was supplied}
     */
    public boolean hasPrivateKey() {
        return hasPrivateKey;
    }

    /**
     * {@return sensitive supplied private material, or null when omitted}
     */
    public String privateKey() {
        return privateKey;
    }

    /**
     * {@return a new mutable, non-thread-safe builder}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@return whether name is explicitly supplied}
     */
    public boolean hasName() {
        return hasName;
    }

    /**
     * {@return whether description is explicitly supplied, including null}
     */
    public boolean hasDescription() {
        return hasDescription;
    }

    /**
     * {@return supplied name, or null; check hasName to distinguish omission}
     */
    public String name() {
        return name;
    }

    /**
     * {@return supplied description, or null; check hasDescription to distinguish omission}
     */
    public String description() {
        return description;
    }

    @Override
    public String toString() {
        return "UpdatePrivateKeyRequest[content=redacted]";
    }

    /**
     * Mutable partial-update builder; built requests retain independent snapshots.
     */
    public static final class Builder {
        private boolean hasPrivateKey;
        private String privateKey;
        private boolean hasName;
        private boolean hasDescription;
        private String name;
        private String description;

        /**
         * Replaces private material, transmitted unchanged; base64 creation support does not imply update support.
         *
         * @param privateKey nonblank sensitive material
         * @return this builder
         */
        public Builder privateKey(String privateKey) {
            this.hasPrivateKey = true;
            this.privateKey = privateKey;
            return this;
        }

        private Builder() {
        }

        /**
         * Includes name in the update without trimming or local server-rule duplication.
         *
         * @param name nonblank name; remote normalization applies
         * @return this builder
         */
        public Builder name(String name) {
            this.hasName = true;
            this.name = name;
            return this;
        }

        /**
         * Includes description in the update.
         *
         * @param description new value, or null to send an explicit clearing request
         * @return this builder
         */
        public Builder description(String description) {
            this.hasDescription = true;
            this.description = description;
            return this;
        }

        /**
         * Creates an immutable update.
         *
         * @return snapshot of supplied fields
         * @throws IllegalArgumentException if no fields were supplied
         */
        public UpdatePrivateKeyRequest build() {
            return new UpdatePrivateKeyRequest(this);
        }

        @Override
        public String toString() {
            return "UpdatePrivateKeyRequest.Builder[content=redacted]";
        }
    }
}
