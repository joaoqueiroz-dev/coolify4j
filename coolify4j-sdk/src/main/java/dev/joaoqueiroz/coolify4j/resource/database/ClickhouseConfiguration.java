package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Immutable clickhouse creation options. Credentials and configuration
 * may contain secrets; explicit accessors preserve values and text output is redacted.
 * No configuration is guessed or encoded automatically.
 *
 * @param adminUser     optional supplied adminUser; null leaves the server default
 * @param adminPassword optional supplied adminPassword; null leaves the server default
 */
public record ClickhouseConfiguration(String adminUser, String adminPassword) implements DatabaseConfiguration {
    /**
     * {@return a new mutable builder with all engine options omitted}
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public DatabaseEngine engine() {
        return DatabaseEngine.CLICKHOUSE;
    }

    @Override
    public String toString() {
        return "ClickhouseConfiguration[content=redacted]";
    }

    /**
     * Mutable builder; null options are omitted and values are not trimmed.
     */
    public static final class Builder {
        private String adminUser;
        private String adminPassword;

        private Builder() {
        }

        /**
         * Supplies adminUser; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder adminUser(String value) {
            this.adminUser = value;
            return this;
        }

        /**
         * Supplies adminPassword; null leaves the server default.
         *
         * @param value optional unchanged value, potentially sensitive
         * @return this builder
         */
        public Builder adminPassword(String value) {
            this.adminPassword = value;
            return this;
        }

        /**
         * {@return immutable engine options}
         */
        public ClickhouseConfiguration build() {
            return new ClickhouseConfiguration(adminUser, adminPassword);
        }

        @Override
        public String toString() {
            return "ClickhouseConfiguration.Builder[content=redacted]";
        }
    }
}
