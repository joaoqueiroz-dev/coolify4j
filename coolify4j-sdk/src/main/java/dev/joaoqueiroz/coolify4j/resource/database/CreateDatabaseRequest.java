package dev.joaoqueiroz.coolify4j.resource.database;

import java.util.List;

import dev.joaoqueiroz.coolify4j.internal.database.DatabaseValidation;

/**
 * Immutable database creation request with typed engine options. Project, server
 * and an environment name or UUID are required. Values are sent unchanged.
 * Creation defaults to private access and does not trigger deployment.
 */
public final class CreateDatabaseRequest {
    private final DatabaseConfiguration configuration;
    private final String serverUuid;
    private final String projectUuid;
    private final String environmentUuid;
    private final String environmentName;
    private final String destinationUuid;
    private final String name;
    private final String description;
    private final String image;
    private final Boolean isPublic;
    private final Integer publicPort;
    private final Integer publicPortTimeout;
    private final String limitsMemory;
    private final String limitsMemorySwap;
    private final Integer limitsMemorySwappiness;
    private final String limitsMemoryReservation;
    private final String limitsCpus;
    private final String limitsCpuset;
    private final Integer limitsCpuShares;
    private final Boolean instantDeploy;
    private final List<String> tags;

    private CreateDatabaseRequest(Builder builder) {
        if (builder.configuration == null) {
            throw new IllegalArgumentException("Database configuration is required.");
        }
        DatabaseValidation.requiredText(builder.serverUuid);
        DatabaseValidation.requiredText(builder.projectUuid);
        if ((builder.environmentUuid == null || builder.environmentUuid.isBlank())
                && (builder.environmentName == null || builder.environmentName.isBlank())) {
            throw new IllegalArgumentException("An environment UUID or name is required.");
        }
        if (builder.publicPort != null && (builder.publicPort < 1024 || builder.publicPort > 65535)) {
            throw new IllegalArgumentException("Public port must be between 1024 and 65535.");
        }
        if (builder.publicPortTimeout != null && builder.publicPortTimeout < 1) {
            throw new IllegalArgumentException("Public port timeout must be positive.");
        }
        if (Boolean.TRUE.equals(builder.isPublic) && builder.publicPort == null) {
            throw new IllegalArgumentException("Public access requires an explicit public port.");
        }
        this.configuration = builder.configuration;
        this.serverUuid = builder.serverUuid;
        this.projectUuid = builder.projectUuid;
        this.environmentUuid = builder.environmentUuid;
        this.environmentName = builder.environmentName;
        this.destinationUuid = builder.destinationUuid;
        this.name = builder.name;
        this.description = builder.description;
        this.image = builder.image;
        this.isPublic = builder.isPublic == null ? Boolean.FALSE : builder.isPublic;
        this.publicPort = builder.publicPort;
        this.publicPortTimeout = builder.publicPortTimeout;
        this.limitsMemory = builder.limitsMemory;
        this.limitsMemorySwap = builder.limitsMemorySwap;
        this.limitsMemorySwappiness = builder.limitsMemorySwappiness;
        this.limitsMemoryReservation = builder.limitsMemoryReservation;
        this.limitsCpus = builder.limitsCpus;
        this.limitsCpuset = builder.limitsCpuset;
        this.limitsCpuShares = builder.limitsCpuShares;
        this.instantDeploy = builder.instantDeploy == null ? Boolean.FALSE : builder.instantDeploy;
        this.tags = DatabaseValidation.snapshot(builder.tags);
    }

    /**
     * Creates a mutable builder for exactly one engine.
     *
     * @param configuration required immutable engine-specific options
     * @return a new builder
     */
    public static Builder builder(DatabaseConfiguration configuration) {
        return new Builder(configuration);
    }

    /**
     * {@return immutable engine-specific options}
     */
    public DatabaseConfiguration configuration() {
        return configuration;
    }

    /**
     * {@return supplied serverUuid, or null when omitted}
     */
    public String serverUuid() {
        return serverUuid;
    }

    /**
     * {@return supplied projectUuid, or null when omitted}
     */
    public String projectUuid() {
        return projectUuid;
    }

    /**
     * {@return supplied environmentUuid, or null when omitted}
     */
    public String environmentUuid() {
        return environmentUuid;
    }

    /**
     * {@return supplied environmentName, or null when omitted}
     */
    public String environmentName() {
        return environmentName;
    }

    /**
     * {@return supplied destinationUuid, or null when omitted}
     */
    public String destinationUuid() {
        return destinationUuid;
    }

    /**
     * {@return supplied name, or null when omitted}
     */
    public String name() {
        return name;
    }

    /**
     * {@return supplied description, or null when omitted}
     */
    public String description() {
        return description;
    }

    /**
     * {@return supplied image, or null when omitted}
     */
    public String image() {
        return image;
    }

    /**
     * {@return supplied isPublic, defaulting to false}
     */
    public Boolean isPublic() {
        return isPublic;
    }

    /**
     * {@return supplied publicPort, or null when omitted}
     */
    public Integer publicPort() {
        return publicPort;
    }

    /**
     * {@return supplied publicPortTimeout, or null when omitted}
     */
    public Integer publicPortTimeout() {
        return publicPortTimeout;
    }

    /**
     * {@return supplied limitsMemory, or null when omitted}
     */
    public String limitsMemory() {
        return limitsMemory;
    }

    /**
     * {@return supplied limitsMemorySwap, or null when omitted}
     */
    public String limitsMemorySwap() {
        return limitsMemorySwap;
    }

    /**
     * {@return supplied limitsMemorySwappiness, or null when omitted}
     */
    public Integer limitsMemorySwappiness() {
        return limitsMemorySwappiness;
    }

    /**
     * {@return supplied limitsMemoryReservation, or null when omitted}
     */
    public String limitsMemoryReservation() {
        return limitsMemoryReservation;
    }

    /**
     * {@return supplied limitsCpus, or null when omitted}
     */
    public String limitsCpus() {
        return limitsCpus;
    }

    /**
     * {@return supplied limitsCpuset, or null when omitted}
     */
    public String limitsCpuset() {
        return limitsCpuset;
    }

    /**
     * {@return supplied limitsCpuShares, or null when omitted}
     */
    public Integer limitsCpuShares() {
        return limitsCpuShares;
    }

    /**
     * {@return supplied instantDeploy, defaulting to false}
     */
    public Boolean instantDeploy() {
        return instantDeploy;
    }

    /**
     * {@return supplied tags, or null when omitted}
     */
    public List<String> tags() {
        return tags;
    }

    @Override
    public String toString() {
        return "CreateDatabaseRequest[content=redacted]";
    }

    /**
     * Mutable builder. Lists are snapshotted by build; no request is sent here.
     */
    public static final class Builder {
        private final DatabaseConfiguration configuration;
        private String serverUuid;
        private String projectUuid;
        private String environmentUuid;
        private String environmentName;
        private String destinationUuid;
        private String name;
        private String description;
        private String image;
        private Boolean isPublic;
        private Integer publicPort;
        private Integer publicPortTimeout;
        private String limitsMemory;
        private String limitsMemorySwap;
        private Integer limitsMemorySwappiness;
        private String limitsMemoryReservation;
        private String limitsCpus;
        private String limitsCpuset;
        private Integer limitsCpuShares;
        private Boolean instantDeploy;
        private List<String> tags;

        private Builder(DatabaseConfiguration configuration) {
            this.configuration = configuration;
        }

        /**
         * Supplies serverUuid; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder serverUuid(String value) {
            this.serverUuid = value;
            return this;
        }

        /**
         * Supplies projectUuid; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder projectUuid(String value) {
            this.projectUuid = value;
            return this;
        }

        /**
         * Supplies environmentUuid; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder environmentUuid(String value) {
            this.environmentUuid = value;
            return this;
        }

        /**
         * Supplies environmentName; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder environmentName(String value) {
            this.environmentName = value;
            return this;
        }

        /**
         * Supplies destinationUuid; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder destinationUuid(String value) {
            this.destinationUuid = value;
            return this;
        }

        /**
         * Supplies name; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder name(String value) {
            this.name = value;
            return this;
        }

        /**
         * Supplies description; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder description(String value) {
            this.description = value;
            return this;
        }

        /**
         * Supplies image; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder image(String value) {
            this.image = value;
            return this;
        }

        /**
         * Supplies isPublic; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder isPublic(boolean value) {
            this.isPublic = value;
            return this;
        }

        /**
         * Supplies publicPort; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder publicPort(Integer value) {
            this.publicPort = value;
            return this;
        }

        /**
         * Supplies publicPortTimeout; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder publicPortTimeout(Integer value) {
            this.publicPortTimeout = value;
            return this;
        }

        /**
         * Supplies limitsMemory; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder limitsMemory(String value) {
            this.limitsMemory = value;
            return this;
        }

        /**
         * Supplies limitsMemorySwap; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder limitsMemorySwap(String value) {
            this.limitsMemorySwap = value;
            return this;
        }

        /**
         * Supplies limitsMemorySwappiness; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder limitsMemorySwappiness(Integer value) {
            this.limitsMemorySwappiness = value;
            return this;
        }

        /**
         * Supplies limitsMemoryReservation; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder limitsMemoryReservation(String value) {
            this.limitsMemoryReservation = value;
            return this;
        }

        /**
         * Supplies limitsCpus; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder limitsCpus(String value) {
            this.limitsCpus = value;
            return this;
        }

        /**
         * Supplies limitsCpuset; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder limitsCpuset(String value) {
            this.limitsCpuset = value;
            return this;
        }

        /**
         * Supplies limitsCpuShares; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder limitsCpuShares(Integer value) {
            this.limitsCpuShares = value;
            return this;
        }

        /**
         * Supplies instantDeploy; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value
         * @return this builder
         */
        public Builder instantDeploy(boolean value) {
            this.instantDeploy = value;
            return this;
        }

        /**
         * Supplies tags; detailed engine/server validation remains server-side.
         *
         * @param value unchanged value, snapshotted on build
         * @return this builder
         */
        public Builder tags(List<String> value) {
            this.tags = value;
            return this;
        }

        /**
         * Validates placement and public-port choices.
         *
         * @return an immutable request
         * @throws IllegalArgumentException if required placement or port options are invalid
         */
        public CreateDatabaseRequest build() {
            return new CreateDatabaseRequest(this);
        }

        @Override
        public String toString() {
            return "CreateDatabaseRequest.Builder[content=redacted]";
        }
    }
}
