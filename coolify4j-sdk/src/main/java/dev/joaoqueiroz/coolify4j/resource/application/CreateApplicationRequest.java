package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Immutable origin/placement and creation configuration. Uses existing project,
 * environment, server and source credentials; the SDK does not provision them.
 */
public final class CreateApplicationRequest {
    private final ApplicationSource source;
    private final String projectUuid;
    private final String serverUuid;
    private final String environmentName;
    private final String environmentUuid;
    private final String destinationUuid;
    private final ApplicationConfiguration configuration;

    private CreateApplicationRequest(Builder b) {
        if (b.source == null || b.configuration == null) {
            throw new IllegalArgumentException("Application source and configuration are required.");
        }
        require(b.projectUuid);
        require(b.serverUuid);
        if ((b.environmentName == null || b.environmentName.isBlank())
                && (b.environmentUuid == null || b.environmentUuid.isBlank())) {
            throw new IllegalArgumentException("An application environment name or UUID is required.");
        }
        var c = b.configuration;
        switch (b.source) {
            case PUBLIC_GIT, GITHUB_APP, GITEA_APP, DEPLOY_KEY -> {
                require(c.gitRepository());
                require(c.gitBranch());
                if (c.buildPack() == null) {
                    throw new IllegalArgumentException("Git applications require a build pack.");
                }
                if (b.source == ApplicationSource.GITHUB_APP) {
                    require(c.githubAppUuid());
                }
                if (b.source == ApplicationSource.GITEA_APP) {
                    require(c.giteaAppUuid());
                }
                if (b.source == ApplicationSource.DEPLOY_KEY) {
                    require(c.privateKeyUuid());
                }
            }
            case DOCKERFILE -> require(c.dockerfile());
            case DOCKER_IMAGE -> require(c.dockerRegistryImageName());
        }
        if (b.source != ApplicationSource.PUBLIC_GIT && (c.hasGitHttpsUsername() || c.hasGitHttpsPassword())) {
            throw new IllegalArgumentException("HTTPS repository credentials require the public/custom Git origin.");
        }
        this.source = b.source;
        this.projectUuid = b.projectUuid;
        this.serverUuid = b.serverUuid;
        this.environmentName = b.environmentName;
        this.environmentUuid = b.environmentUuid;
        this.destinationUuid = b.destinationUuid;
        this.configuration = c;
    }

    private static void require(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Required application placement or source field is missing.");
        }
    }

    /**
     * Creates a mutable builder for a specific origin.
     *
     * @param source creation origin
     * @return new builder
     */
    public static Builder builder(ApplicationSource source) {
        return new Builder(source);
    }

    /**
     * {@return creation origin}
     */
    public ApplicationSource source() {
        return source;
    }

    /**
     * {@return project UUID}
     */
    public String projectUuid() {
        return projectUuid;
    }

    /**
     * {@return server UUID}
     */
    public String serverUuid() {
        return serverUuid;
    }

    /**
     * {@return optional environment name, looked up before UUID upstream}
     */
    public String environmentName() {
        return environmentName;
    }

    /**
     * {@return optional environment UUID}
     */
    public String environmentUuid() {
        return environmentUuid;
    }

    /**
     * {@return optional destination UUID}
     */
    public String destinationUuid() {
        return destinationUuid;
    }

    /**
     * {@return immutable configuration}
     */
    public ApplicationConfiguration configuration() {
        return configuration;
    }

    @Override
    public String toString() {
        return "CreateApplicationRequest[content=redacted]";
    }

    /**
     * Mutable placement builder; source-specific validation occurs at build.
     */
    public static final class Builder {
        private final ApplicationSource source;
        private String projectUuid;
        private String serverUuid;
        private String environmentName;
        private String environmentUuid;
        private String destinationUuid;
        private ApplicationConfiguration configuration;

        private Builder(ApplicationSource source) {
            this.source = source;
        }

        /**
         * Supplies projectUuid.
         *
         * @param value unchanged placement value
         * @return this builder
         */
        public Builder projectUuid(String value) {
            this.projectUuid = value;
            return this;
        }

        /**
         * Supplies serverUuid.
         *
         * @param value unchanged placement value
         * @return this builder
         */
        public Builder serverUuid(String value) {
            this.serverUuid = value;
            return this;
        }

        /**
         * Supplies environmentName.
         *
         * @param value unchanged placement value
         * @return this builder
         */
        public Builder environmentName(String value) {
            this.environmentName = value;
            return this;
        }

        /**
         * Supplies environmentUuid.
         *
         * @param value unchanged placement value
         * @return this builder
         */
        public Builder environmentUuid(String value) {
            this.environmentUuid = value;
            return this;
        }

        /**
         * Supplies destinationUuid.
         *
         * @param value unchanged placement value
         * @return this builder
         */
        public Builder destinationUuid(String value) {
            this.destinationUuid = value;
            return this;
        }

        /**
         * Supplies configuration.
         *
         * @param value immutable configuration
         * @return this builder
         */
        public Builder configuration(ApplicationConfiguration value) {
            this.configuration = value;
            return this;
        }

        /**
         * Validates required placement and origin-specific fields.
         *
         * @return immutable request
         * @throws IllegalArgumentException if required input is missing or incompatible
         */
        public CreateApplicationRequest build() {
            return new CreateApplicationRequest(this);
        }

        @Override
        public String toString() {
            return "CreateApplicationRequest.Builder[content=redacted]";
        }
    }
}
