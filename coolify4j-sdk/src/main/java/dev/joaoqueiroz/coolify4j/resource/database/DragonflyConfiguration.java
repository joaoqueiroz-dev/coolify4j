package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Immutable dragonfly creation options. Credentials and configuration
 * may contain secrets; explicit accessors preserve values and text output is redacted.
 * No configuration is guessed or encoded automatically.
 *
 * @param password optional supplied password; null leaves the server default
 */
public record DragonflyConfiguration(String password) implements DatabaseConfiguration {
    /**
     * {@return a new mutable builder with all engine options omitted}
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public DatabaseEngine engine() {
        return DatabaseEngine.DRAGONFLY;
    }

    @Override
    public String toString() {
        return "DragonflyConfiguration[content=redacted]";
    }

    /**
     * Mutable builder; null options are omitted and values are not trimmed.
     */
    public static final class Builder {
        private String password;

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
         * {@return immutable engine options}
         */
        public DragonflyConfiguration build() {
            return new DragonflyConfiguration(password);
        }

        @Override
        public String toString() {
            return "DragonflyConfiguration.Builder[content=redacted]";
        }
    }
}
