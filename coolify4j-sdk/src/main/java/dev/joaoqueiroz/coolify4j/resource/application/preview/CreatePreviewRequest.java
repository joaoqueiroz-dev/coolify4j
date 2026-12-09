package dev.joaoqueiroz.coolify4j.resource.application.preview;

/**
 * Immutable preview creation or redeployment choices. Null optional values are omitted.
 * The server resolves omitted providers from the preview or GitHub/GitLab/Gitea App source.
 * Docker Image previews use dockerTag and cannot use gitType or commit. Whether a new image tag
 * or provider is required depends on the application's existing state and is checked by the server.
 */
public final class CreatePreviewRequest {
    private final int pullRequestId;
    private final String pullRequestHtmlUrl;
    private final PreviewGitType gitType;
    private final String commit;
    private final String dockerTag;
    private final Boolean force;
    private final Boolean instantDeploy;

    private CreatePreviewRequest(Builder builder) {
        if (builder.pullRequestId <= 0) {
            throw new IllegalArgumentException("Preview identifier must be positive.");
        }
        if (builder.commit != null && !builder.commit.matches("[0-9a-fA-F]{7,40}")) {
            throw new IllegalArgumentException("Preview commit must contain 7 to 40 hexadecimal characters.");
        }
        if (builder.dockerTag != null && !builder.dockerTag.matches("[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}")) {
            throw new IllegalArgumentException("Preview Docker tag has an invalid format.");
        }
        if (builder.dockerTag != null && (builder.gitType != null || builder.commit != null)) {
            throw new IllegalArgumentException("Docker Image preview choices cannot include Git provider or commit.");
        }
        if (builder.gitType == PreviewGitType.BITBUCKET && builder.commit == null) {
            throw new IllegalArgumentException("An explicit Bitbucket provider requires a commit.");
        }
        pullRequestId = builder.pullRequestId;
        pullRequestHtmlUrl = builder.pullRequestHtmlUrl;
        gitType = builder.gitType;
        commit = builder.commit;
        dockerTag = builder.dockerTag;
        force = builder.force;
        instantDeploy = builder.instantDeploy;
    }

    /**
     * Creates a builder for a preview's pull request identifier.
     *
     * @param pullRequestId positive preview identifier, at most Integer.MAX_VALUE
     * @return mutable builder; built requests are independent snapshots
     */
    public static Builder builder(int pullRequestId) {
        return new Builder(pullRequestId);
    }

    /**
     * {@return positive preview identifier}
     */
    public int pullRequestId() {
        return pullRequestId;
    }

    /**
     * {@return optional unchanged URL, validated by the server}
     */
    public String pullRequestHtmlUrl() {
        return pullRequestHtmlUrl;
    }

    /**
     * {@return optional Git provider}
     */
    public PreviewGitType gitType() {
        return gitType;
    }

    /**
     * {@return optional commit SHA}
     */
    public String commit() {
        return commit;
    }

    /**
     * {@return optional Docker image tag}
     */
    public String dockerTag() {
        return dockerTag;
    }

    /**
     * {@return optional rebuild-without-cache choice; the server defaults to false}
     */
    public Boolean force() {
        return force;
    }

    /**
     * {@return optional deployment choice; the server defaults to true}
     */
    public Boolean instantDeploy() {
        return instantDeploy;
    }

    @Override
    public String toString() {
        return "CreatePreviewRequest[content=redacted]";
    }

    /**
     * Mutable builder for independent immutable requests. Builders are not thread safe.
     */
    public static final class Builder {
        private final int pullRequestId;
        private String pullRequestHtmlUrl;
        private PreviewGitType gitType;
        private String commit;
        private String dockerTag;
        private Boolean force;
        private Boolean instantDeploy;

        private Builder(int pullRequestId) {
            this.pullRequestId = pullRequestId;
        }

        /**
         * Sets an optional request URL; the server validates its URL format and 2048-character limit.
         * Null omits the field and does not clear an existing URL.
         *
         * @param value request URL, or null to omit
         * @return this builder
         */
        public Builder pullRequestHtmlUrl(String value) {
            pullRequestHtmlUrl = value;
            return this;
        }

        /**
         * Selects the Git provider for preview creation or redeployment.
         *
         * @param value provider, or null to use the preview/source provider
         * @return this builder
         */
        public Builder gitType(PreviewGitType value) {
            gitType = value;
            return this;
        }

        /**
         * Selects an explicit Git commit for the preview deployment.
         *
         * @param value 7 to 40 hexadecimal characters, or null to omit
         * @return this builder
         */
        public Builder commit(String value) {
            commit = value;
            return this;
        }

        /**
         * Selects the image tag for a Docker Image preview.
         *
         * @param value Docker Image tag, or null to preserve an existing preview tag
         * @return this builder
         */
        public Builder dockerTag(String value) {
            dockerTag = value;
            return this;
        }

        /**
         * Controls whether deployment rebuilds without the existing cache.
         *
         * @param value rebuild without cache, or null to use the server default
         * @return this builder
         */
        public Builder force(Boolean value) {
            force = value;
            return this;
        }

        /**
         * Controls whether preview configuration also requests a deployment.
         *
         * @param value false to configure without deployment, or null to use the server default
         * @return this builder
         */
        public Builder instantDeploy(Boolean value) {
            instantDeploy = value;
            return this;
        }

        /**
         * {@return validated immutable snapshot}
         */
        public CreatePreviewRequest build() {
            return new CreatePreviewRequest(this);
        }
    }
}
