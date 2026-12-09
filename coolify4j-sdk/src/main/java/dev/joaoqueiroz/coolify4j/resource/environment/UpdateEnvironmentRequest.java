package dev.joaoqueiroz.coolify4j.resource.environment;

/**
 * Immutable partial update. Fields not set on the builder are omitted. Setting a
 * field to null sends JSON null explicitly; the server decides normalization and
 * validation. In particular, null name is not guaranteed to remain null remotely.
 */
public final class UpdateEnvironmentRequest {
    private final boolean hasName;
    private final boolean hasDescription;
    private final String name;
    private final String description;

    private UpdateEnvironmentRequest(Builder builder) {
        if (!builder.hasName && !builder.hasDescription) {
            throw new IllegalArgumentException("At least one environment update field is required.");
        }
        this.hasName = builder.hasName;
        this.hasDescription = builder.hasDescription;
        this.name = builder.name;
        this.description = builder.description;
    }

    /**
     * {@return a new mutable, non-thread-safe builder}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@return whether name is explicitly supplied, including null}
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
        return "UpdateEnvironmentRequest[content=redacted]";
    }

    /**
     * Mutable partial-update builder; built requests retain independent snapshots.
     */
    public static final class Builder {
        private boolean hasName;
        private boolean hasDescription;
        private String name;
        private String description;

        private Builder() {
        }

        /**
         * Includes name in the update without trimming or local server-rule duplication.
         *
         * @param name new value or explicit null; remote normalization applies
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
        public UpdateEnvironmentRequest build() {
            return new UpdateEnvironmentRequest(this);
        }

        @Override
        public String toString() {
            return "UpdateEnvironmentRequest.Builder[content=redacted]";
        }
    }
}
