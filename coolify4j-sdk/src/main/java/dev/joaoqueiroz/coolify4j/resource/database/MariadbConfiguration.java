package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Immutable mariadb creation options. Credentials and configuration
 * may contain secrets; explicit accessors preserve values and text output is redacted.
 * No configuration is guessed or encoded automatically.
 *
 * @param rootPassword        optional supplied rootPassword; null leaves the server default
 * @param user                optional supplied user; null leaves the server default
 * @param password            optional supplied password; null leaves the server default
 * @param database            optional supplied database; null leaves the server default
 * @param configurationBase64 optional supplied base64-encoded UTF-8 configuration; null leaves the server default
 */
public record MariadbConfiguration(String rootPassword, String user, String password, String database,
                                   String configurationBase64) implements DatabaseConfiguration {
    /**
     * {@return a new mutable builder with all engine options omitted}
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public DatabaseEngine engine() {
        return DatabaseEngine.MARIADB;
    }

    @Override
    public String toString() {
        return "MariadbConfiguration[content=redacted]";
    }

    /**
     * Mutable builder; null options are omitted and values are not trimmed.
     */
    public static final class Builder {
        private String rootPassword;
        private String user;
        private String password;
        private String database;
        private String configurationBase64;

        private Builder() {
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
         * Supplies user; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder user(String value) {
            this.user = value;
            return this;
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
        public MariadbConfiguration build() {
            return new MariadbConfiguration(rootPassword, user, password, database, configurationBase64);
        }

        @Override
        public String toString() {
            return "MariadbConfiguration.Builder[content=redacted]";
        }
    }
}
