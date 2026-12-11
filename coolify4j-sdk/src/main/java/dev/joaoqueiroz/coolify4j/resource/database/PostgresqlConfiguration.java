package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Immutable postgresql creation options. Credentials and configuration
 * may contain secrets; explicit accessors preserve values and text output is redacted.
 * No configuration is guessed or encoded automatically.
 *
 * @param user                optional supplied user; null leaves the server default
 * @param password            optional supplied password; null leaves the server default
 * @param database            optional supplied database; null leaves the server default
 * @param initdbArgs          optional supplied initdbArgs; null leaves the server default
 * @param hostAuthMethod      optional supplied hostAuthMethod; null leaves the server default
 * @param configurationBase64 optional supplied base64-encoded UTF-8 configuration; null leaves the server default
 */
public record PostgresqlConfiguration(String user, String password, String database, String initdbArgs,
                                      String hostAuthMethod,
                                      String configurationBase64) implements DatabaseConfiguration {
    /**
     * {@return a new mutable builder with all engine options omitted}
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public DatabaseEngine engine() {
        return DatabaseEngine.POSTGRESQL;
    }

    @Override
    public String toString() {
        return "PostgresqlConfiguration[content=redacted]";
    }

    /**
     * Mutable builder; null options are omitted and values are not trimmed.
     */
    public static final class Builder {
        private String user;
        private String password;
        private String database;
        private String initdbArgs;
        private String hostAuthMethod;
        private String configurationBase64;

        private Builder() {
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
         * Supplies initdbArgs; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder initdbArgs(String value) {
            this.initdbArgs = value;
            return this;
        }

        /**
         * Supplies hostAuthMethod; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder hostAuthMethod(String value) {
            this.hostAuthMethod = value;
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
        public PostgresqlConfiguration build() {
            return new PostgresqlConfiguration(user, password, database, initdbArgs, hostAuthMethod,
                    configurationBase64);
        }

        @Override
        public String toString() {
            return "PostgresqlConfiguration.Builder[content=redacted]";
        }
    }
}
