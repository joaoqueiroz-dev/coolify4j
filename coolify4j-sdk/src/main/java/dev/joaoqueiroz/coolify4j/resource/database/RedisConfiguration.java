package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Immutable redis creation options. Credentials and configuration
 * may contain secrets; explicit accessors preserve values and text output is redacted.
 * No configuration is guessed or encoded automatically.
 *
 * @param password            optional supplied password; null leaves the server default
 * @param configurationBase64 optional supplied base64-encoded UTF-8 configuration; null leaves the server default
 */
public record RedisConfiguration(String password, String configurationBase64) implements DatabaseConfiguration {
    /**
     * {@return a new mutable builder with all engine options omitted}
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public DatabaseEngine engine() {
        return DatabaseEngine.REDIS;
    }

    @Override
    public String toString() {
        return "RedisConfiguration[content=redacted]";
    }

    /**
     * Mutable builder; null options are omitted and values are not trimmed.
     */
    public static final class Builder {
        private String password;
        private String configurationBase64;

        private Builder() {
        }

        /**
         * Supplies password; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder password(String value) {
            this.password = value;
            return this;
        }

        /**
         * Supplies base64-encoded UTF-8 configuration; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder configurationBase64(String value) {
            this.configurationBase64 = value;
            return this;
        }

        /**
         * {@return immutable engine options}
         */
        public RedisConfiguration build() {
            return new RedisConfiguration(password, configurationBase64);
        }

        @Override
        public String toString() {
            return "RedisConfiguration.Builder[content=redacted]";
        }
    }
}
