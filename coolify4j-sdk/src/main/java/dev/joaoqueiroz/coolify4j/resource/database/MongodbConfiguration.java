package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Immutable mongodb creation options. Credentials and configuration
 * may contain secrets; explicit accessors preserve values and text output is redacted.
 * No configuration is guessed or encoded automatically.
 *
 * @param rootUsername        optional supplied rootUsername; null leaves the server default
 * @param rootPassword        optional supplied rootPassword; null leaves the server default
 * @param database            optional supplied database; null leaves the server default
 * @param configurationBase64 optional supplied base64-encoded UTF-8 configuration; null leaves the server default
 */
public record MongodbConfiguration(String rootUsername, String rootPassword, String database,
                                   String configurationBase64) implements DatabaseConfiguration {
    /**
     * {@return a new mutable builder with all engine options omitted}
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public DatabaseEngine engine() {
        return DatabaseEngine.MONGODB;
    }

    @Override
    public String toString() {
        return "MongodbConfiguration[content=redacted]";
    }

    /**
     * Mutable builder; null options are omitted and values are not trimmed.
     */
    public static final class Builder {
        private String rootUsername;
        private String rootPassword;
        private String database;
        private String configurationBase64;

        private Builder() {
        }

        /**
         * Supplies rootUsername; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder rootUsername(String value) {
            this.rootUsername = value;
            return this;
        }

        /**
         * Supplies rootPassword; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder rootPassword(String value) {
            this.rootPassword = value;
            return this;
        }

        /**
         * Supplies database; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder database(String value) {
            this.database = value;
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
        public MongodbConfiguration build() {
            return new MongodbConfiguration(rootUsername, rootPassword, database, configurationBase64);
        }

        @Override
        public String toString() {
            return "MongodbConfiguration.Builder[content=redacted]";
        }
    }
}
