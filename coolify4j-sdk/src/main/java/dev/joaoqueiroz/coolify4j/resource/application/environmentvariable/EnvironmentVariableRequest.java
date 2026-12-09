package dev.joaoqueiroz.coolify4j.resource.application.environmentvariable;

/**
 * Immutable create/update/upsert item identified by key and preview selection.
 * Omitted value/comment differ from explicit null; omitted flags leave server
 * defaults or existing values intact. Content is transmitted without normalization.
 * No secure erasure of sensitive in-memory strings is promised.
 */
public final class EnvironmentVariableRequest {
    private final String key;
    private final boolean preview;
    private final boolean hasValue;
    private final String value;
    private final boolean hasComment;
    private final String comment;
    private final Boolean literal;
    private final Boolean multiline;
    private final Boolean shownOnce;
    private final Boolean runtime;
    private final Boolean buildtime;

    private EnvironmentVariableRequest(Builder b) {
        if (b.key == null || b.key.isBlank() || b.key.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Environment variable key must be nonblank without controls.");
        }
        this.key = b.key;
        this.preview = b.preview;
        this.hasValue = b.hasValue;
        this.value = b.value;
        this.hasComment = b.hasComment;
        this.comment = b.comment;
        this.literal = b.literal;
        this.multiline = b.multiline;
        this.shownOnce = b.shownOnce;
        this.runtime = b.runtime;
        this.buildtime = b.buildtime;
    }

    /**
     * Starts an item selecting a regular variable by default.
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
     * {@return preview selection, false by default}
     */
    public boolean preview() {
        return preview;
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

    /**
     * {@return supplied runtime flag, or null when omitted}
     */
    public Boolean runtime() {
        return runtime;
    }

    /**
     * {@return supplied buildtime flag, or null when omitted}
     */
    public Boolean buildtime() {
        return buildtime;
    }

    @Override
    public String toString() {
        return "EnvironmentVariableRequest[content=redacted]";
    }

    /**
     * Mutable, non-thread-safe builder; built requests are independent snapshots.
     */
    public static final class Builder {
        private final String key;
        private boolean preview;
        private boolean hasValue;
        private String value;
        private boolean hasComment;
        private String comment;
        private Boolean literal;
        private Boolean multiline;
        private Boolean shownOnce;
        private Boolean runtime;
        private Boolean buildtime;

        private Builder(String key) {
            this.key = key;
        }

        /**
         * Selects regular or preview variable; does not move/rename an existing variable.
         *
         * @param preview preview selection
         * @return this builder
         */
        public Builder preview(boolean preview) {
            this.preview = preview;
            return this;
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
         * Supplies runtime; the server decides field-specific behavior.
         *
         * @param value explicit flag
         * @return this builder
         */
        public Builder runtime(boolean value) {
            this.runtime = value;
            return this;
        }

        /**
         * Supplies buildtime; the server decides field-specific behavior.
         *
         * @param value explicit flag
         * @return this builder
         */
        public Builder buildtime(boolean value) {
            this.buildtime = value;
            return this;
        }

        /**
         * Validates the key and snapshots the request.
         *
         * @return immutable item
         * @throws IllegalArgumentException if key is blank or contains controls
         */
        public EnvironmentVariableRequest build() {
            return new EnvironmentVariableRequest(this);
        }

        @Override
        public String toString() {
            return "EnvironmentVariableRequest.Builder[content=redacted]";
        }
    }
}
