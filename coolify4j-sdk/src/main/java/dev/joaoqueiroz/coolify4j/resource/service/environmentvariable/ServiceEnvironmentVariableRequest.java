package dev.joaoqueiroz.coolify4j.resource.service.environmentvariable;

/**
 * Immutable create/update/upsert item identified by key.
 * Omitted value/comment differ from explicit null; omitted flags leave server
 * defaults or existing values intact. Content is transmitted without normalization.
 * No secure erasure of sensitive in-memory strings is promised.
 */
public final class ServiceEnvironmentVariableRequest {
    private final String key;
    private final boolean hasValue;
    private final String value;
    private final boolean hasComment;
    private final String comment;
    private final Boolean literal;
    private final Boolean multiline;
    private final Boolean shownOnce;

    private ServiceEnvironmentVariableRequest(Builder builder) {
        if (builder.key == null || builder.key.isBlank() || builder.key.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Environment variable key must be nonblank without controls.");
        }
        if (builder.comment != null && builder.comment.codePointCount(0, builder.comment.length()) > 256) {
            throw new IllegalArgumentException("Variable comment must not exceed 256 characters.");
        }
        this.key = builder.key;
        this.hasValue = builder.hasValue;
        this.value = builder.value;
        this.hasComment = builder.hasComment;
        this.comment = builder.comment;
        this.literal = builder.literal;
        this.multiline = builder.multiline;
        this.shownOnce = builder.shownOnce;
    }

    /**
     * Starts an item identified by its unchanged key.
     *
     * @param key nonblank key; normalization and syntax rules remain server-side
     * @return mutable builder
     */
    public static Builder builder(String key) {
        return new Builder(key);
    }

    /**
     * {@return unchanged variable key}
     */
    public String key() {
        return key;
    }

    /**
     * {@return whether value was explicitly supplied, including null}
     */
    public boolean hasValue() {
        return hasValue;
    }

    /**
     * {@return sensitive supplied value; null may mean omission}
     */
    public String value() {
        return value;
    }

    /**
     * {@return whether comment was explicitly supplied, including null}
     */
    public boolean hasComment() {
        return hasComment;
    }

    /**
     * {@return supplied comment; null may mean omission}
     */
    public String comment() {
        return comment;
    }

    /**
     * {@return supplied literal flag, or null when omitted}
     */
    public Boolean literal() {
        return literal;
    }

    /**
     * {@return supplied multiline flag, or null when omitted}
     */
    public Boolean multiline() {
        return multiline;
    }

    /**
     * {@return supplied shownOnce flag, or null when omitted}
     */
    public Boolean shownOnce() {
        return shownOnce;
    }

    @Override
    public String toString() {
        return "ServiceEnvironmentVariableRequest[content=redacted]";
    }

    /**
     * Mutable, non-thread-safe builder; built requests are independent snapshots.
     */
    public static final class Builder {
        private final String key;
        private boolean hasValue;
        private String value;
        private boolean hasComment;
        private String comment;
        private Boolean literal;
        private Boolean multiline;
        private Boolean shownOnce;

        private Builder(String key) {
            this.key = key;
        }

        /**
         * Supplies a sensitive value unchanged, including explicit null or empty text.
         *
         * @param value new value
         * @return this builder
         */
        public Builder value(String value) {
            this.hasValue = true;
            this.value = value;
            return this;
        }

        /**
         * Supplies comment, including explicit null.
         *
         * @param comment new comment
         * @return this builder
         */
        public Builder comment(String comment) {
            this.hasComment = true;
            this.comment = comment;
            return this;
        }

        /**
         * Supplies literal; the server decides field-specific behavior.
         *
         * @param value explicit flag
         * @return this builder
         */
        public Builder literal(boolean value) {
            this.literal = value;
            return this;
        }

        /**
         * Supplies multiline; the server decides field-specific behavior.
         *
         * @param value explicit flag
         * @return this builder
         */
        public Builder multiline(boolean value) {
            this.multiline = value;
            return this;
        }

        /**
         * Supplies shownOnce; false cannot unlock an already locked variable.
         *
         * @param value explicit flag
         * @return this builder
         */
        public Builder shownOnce(boolean value) {
            this.shownOnce = value;
            return this;
        }

        /**
         * Validates the key and snapshots the request.
         *
         * @return immutable item
         * @throws IllegalArgumentException if key is blank or contains controls
         */
        public ServiceEnvironmentVariableRequest build() {
            return new ServiceEnvironmentVariableRequest(this);
        }

        @Override
        public String toString() {
            return "ServiceEnvironmentVariableRequest.Builder[content=redacted]";
        }
    }
}
