package dev.joaoqueiroz.coolify4j.resource.deployment;

import java.util.Collections;
import java.util.List;

/**
 * Immutable deployment trigger selection and options. Choose resource UUIDs or
 * tags, never both. Lists are comma-joined for the API, so individual entries
 * cannot contain commas. No SDK retries or cancellation happen while building.
 */
public final class TriggerDeploymentRequest {
    private final List<String> resourceUuids;
    private final List<String> tags;
    private final boolean force;
    private final Integer pullRequestId;
    private final String dockerTag;
    private final CancelPreviousDeployments cancelPrevious;

    private TriggerDeploymentRequest(Builder builder) {
        resourceUuids = snapshot(builder.resourceUuids, false);
        tags = snapshot(builder.tags, true);
        if (resourceUuids.isEmpty() == tags.isEmpty()) {
            throw new IllegalArgumentException("Choose resource UUIDs or tags, but not both.");
        }
        if (builder.pullRequestId != null && (builder.pullRequestId <= 0 || !tags.isEmpty())) {
            throw new IllegalArgumentException("Preview identifier must be positive and cannot be used with tags.");
        }
        if (builder.dockerTag != null && (builder.dockerTag.isBlank() || builder.pullRequestId == null)) {
            throw new IllegalArgumentException("Docker tag must be nonblank and requires a preview identifier.");
        }
        if (builder.cancelPrevious == null) {
            throw new IllegalArgumentException("Previous deployment cancellation policy is required.");
        }
        force = builder.force;
        pullRequestId = builder.pullRequestId;
        dockerTag = builder.dockerTag;
        cancelPrevious = builder.cancelPrevious;
    }

    private static List<String> snapshot(List<String> values, boolean allowWhitespace) {
        if (values == null) {
            return List.of();
        }
        for (String value : values) {
            if (value == null || value.isBlank()
                    || (!allowWhitespace && (value.equals(".") || value.equals("..")))
                    || value.indexOf(',') >= 0 || value.codePoints().anyMatch(Character::isISOControl)
                    || value.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))
                    || (!allowWhitespace && value.codePoints().anyMatch(c ->
                    Character.isWhitespace(c) || Character.isSpaceChar(c)))) {
                throw new IllegalArgumentException("Trigger selections must be nonblank without controls or embedded " +
                        "commas.");
            }
        }
        return List.copyOf(values);
    }

    /**
     * {@return a new mutable, non-thread-safe builder}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@return immutable selected resource UUIDs, empty when selecting tags}
     */
    public List<String> resourceUuids() {
        return resourceUuids;
    }

    /**
     * {@return immutable selected tags, empty when selecting UUIDs}
     */
    public List<String> tags() {
        return tags;
    }

    /**
     * {@return force-rebuild choice, false by default}
     */
    public boolean force() {
        return force;
    }

    /**
     * {@return optional positive preview identifier}
     */
    public Integer pullRequestId() {
        return pullRequestId;
    }

    /**
     * {@return optional Docker image preview tag, validated further by the server}
     */
    public String dockerTag() {
        return dockerTag;
    }

    /**
     * {@return explicit previous-deployment cancellation policy, NONE by default}
     */
    public CancelPreviousDeployments cancelPrevious() {
        return cancelPrevious;
    }

    @Override
    public String toString() {
        return "TriggerDeploymentRequest[content=redacted]";
    }

    /**
     * Mutable builder; built selections retain immutable snapshots.
     */
    public static final class Builder {
        private List<String> resourceUuids;
        private List<String> tags;
        private boolean force;
        private Integer pullRequestId;
        private String dockerTag;
        private CancelPreviousDeployments cancelPrevious = CancelPreviousDeployments.NONE;

        private Builder() {
        }

        /**
         * Selects one resource UUID.
         *
         * @param value opaque resource identifier
         * @return this builder
         */
        public Builder resourceUuid(String value) {
            resourceUuids = Collections.singletonList(value);
            return this;
        }

        /**
         * Selects multiple resources.
         *
         * @param values resource identifiers without embedded commas
         * @return this builder
         */
        public Builder resourceUuids(List<String> values) {
            resourceUuids = values;
            return this;
        }

        /**
         * Selects one tag, potentially matching multiple resources.
         *
         * @param value exact tag name
         * @return this builder
         */
        public Builder tag(String value) {
            tags = Collections.singletonList(value);
            return this;
        }

        /**
         * Selects multiple tags.
         *
         * @param values exact tag names without embedded commas
         * @return this builder
         */
        public Builder tags(List<String> values) {
            tags = values;
            return this;
        }

        /**
         * Sets force rebuild without cache.
         *
         * @param value explicit force choice
         * @return this builder
         */
        public Builder force(boolean value) {
            force = value;
            return this;
        }

        /**
         * Selects a preview using the canonical pull_request_id wire key.
         *
         * @param value positive preview identifier, or null to omit
         * @return this builder
         */
        public Builder pullRequestId(Integer value) {
            pullRequestId = value;
            return this;
        }

        /**
         * Sets a Docker image preview tag; may also require write permission.
         *
         * @param value optional nonblank tag requiring pullRequestId
         * @return this builder
         */
        public Builder dockerTag(String value) {
            dockerTag = value;
            return this;
        }

        /**
         * Controls cancellation of matching older deployments on the server.
         *
         * @param value explicit policy, not null
         * @return this builder
         */
        public Builder cancelPrevious(CancelPreviousDeployments value) {
            cancelPrevious = value;
            return this;
        }

        /**
         * Creates an immutable validated request.
         *
         * @return request snapshot
         * @throws IllegalArgumentException if selection or option combinations are invalid
         */
        public TriggerDeploymentRequest build() {
            return new TriggerDeploymentRequest(this);
        }

        @Override
        public String toString() {
            return "TriggerDeploymentRequest.Builder[content=redacted]";
        }
    }
}
