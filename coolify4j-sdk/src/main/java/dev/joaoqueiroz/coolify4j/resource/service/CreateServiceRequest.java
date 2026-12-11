package dev.joaoqueiroz.coolify4j.resource.service;

import java.util.List;
import java.util.Objects;

import dev.joaoqueiroz.coolify4j.internal.service.ServiceValidation;

/**
 * Immutable service creation request with exactly one source: a one-click type or Base64 Compose content.
 * Values are transmitted unchanged. Compose encoding, YAML, template availability and domain syntax remain
 * server validations. Requests are snapshots; builders are mutable and not thread-safe.
 * Sensitive text remains in memory and is redacted from text representations.
 */
public final class CreateServiceRequest {
    private final String type;
    private final String dockerComposeRaw;
    private final boolean instantDeploy;
    private final boolean forceDomainOverride;
    private final String projectUuid;
    private final String serverUuid;
    private final String environmentUuid;
    private final String environmentName;
    private final String destinationUuid;
    private final String name;
    private final String description;
    private final Boolean connectToDockerNetwork;
    private final Boolean containerLabelEscapeEnabled;
    private final Boolean redactAllEnvValuesInLogs;
    private final List<ServiceContainerUrl> urls;
    private final List<String> tags;

    private CreateServiceRequest(Builder builder) {
        ServiceValidation.identifier(builder.projectUuid);
        ServiceValidation.identifier(builder.serverUuid);
        if (builder.environmentUuid == null && builder.environmentName == null) {
            throw new IllegalArgumentException("An environment UUID or name is required.");
        }
        if (builder.environmentUuid != null) {
            ServiceValidation.identifier(builder.environmentUuid);
        }
        if (builder.environmentName != null) {
            ServiceValidation.requiredText(builder.environmentName);
        }
        if (builder.destinationUuid != null) {
            ServiceValidation.identifier(builder.destinationUuid);
        }
        if (builder.name != null) {
            ServiceValidation.requiredText(builder.name);
            if (builder.name.codePointCount(0, builder.name.length()) > 255) {
                throw new IllegalArgumentException("Service name must not exceed 255 characters.");
            }
        }
        this.type = builder.type;
        this.dockerComposeRaw = builder.dockerComposeRaw;
        this.instantDeploy = builder.instantDeploy;
        this.forceDomainOverride = builder.forceDomainOverride;
        this.projectUuid = builder.projectUuid;
        this.serverUuid = builder.serverUuid;
        this.environmentUuid = builder.environmentUuid;
        this.environmentName = builder.environmentName;
        this.destinationUuid = builder.destinationUuid;
        this.name = builder.name;
        this.description = builder.description;
        this.connectToDockerNetwork = builder.connectToDockerNetwork;
        this.containerLabelEscapeEnabled = builder.containerLabelEscapeEnabled;
        this.redactAllEnvValuesInLogs = builder.redactAllEnvValuesInLogs;
        if (builder.urls != null && builder.urls.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Container URLs must not contain null entries.");
        }
        this.urls = builder.urls == null ? null : List.copyOf(builder.urls);
        if (builder.tags != null) {
            for (String tag : builder.tags) {
                ServiceValidation.requiredText(tag);
                if (tag.codePointCount(0, tag.length()) < 2) {
                    throw new IllegalArgumentException("Tag names must contain at least two characters.");
                }
            }
        }
        this.tags = builder.tags == null ? null : List.copyOf(builder.tags);
    }

    /**
     * Starts a request for an installed one-click template without hard-coding a template catalog.
     *
     * @param type nonblank template key; availability is checked by Coolify
     * @return new builder
     */
    public static Builder oneClick(String type) {
        ServiceValidation.requiredText(type);
        return new Builder(type, null);
    }

    /**
     * Starts a custom Compose request. Encode UTF-8 Compose text as Base64 before calling this factory.
     * The SDK does not re-encode or parse the supplied content.
     *
     * @param base64Compose nonblank Base64-encoded Compose text
     * @return new builder
     */
    public static Builder dockerCompose(String base64Compose) {
        if (base64Compose == null || base64Compose.isBlank()) {
            throw new IllegalArgumentException("Base64 Compose content is required.");
        }
        return new Builder(null, base64Compose);
    }

    /**
     * {@return one-click type, or null for Compose}
     */
    public String type() {
        return type;
    }

    /**
     * {@return sensitive Base64 Compose content, or null for one-click}
     */
    public String dockerComposeRaw() {
        return dockerComposeRaw;
    }

    /**
     * {@return whether to start immediately; false by default}
     */
    public boolean instantDeploy() {
        return instantDeploy;
    }

    /**
     * {@return whether domain conflicts may be overridden; false by default}
     */
    public boolean forceDomainOverride() {
        return forceDomainOverride;
    }

    /**
     * {@return required project UUID}
     */
    public String projectUuid() {
        return projectUuid;
    }

    /**
     * {@return required server UUID}
     */
    public String serverUuid() {
        return serverUuid;
    }

    /**
     * {@return environment UUID; at least one environment selector is required}
     */
    public String environmentUuid() {
        return environmentUuid;
    }

    /**
     * {@return environment name; the server tries name before UUID}
     */
    public String environmentName() {
        return environmentName;
    }

    /**
     * {@return destination UUID; required by the server when multiple destinations exist}
     */
    public String destinationUuid() {
        return destinationUuid;
    }

    /**
     * {@return optional service name}
     */
    public String name() {
        return name;
    }

    /**
     * {@return optional description}
     */
    public String description() {
        return description;
    }

    /**
     * {@return optional predefined-network flag; some templates always connect}
     */
    public Boolean connectToDockerNetwork() {
        return connectToDockerNetwork;
    }

    /**
     * {@return optional label escaping flag; server default is true}
     */
    public Boolean containerLabelEscapeEnabled() {
        return containerLabelEscapeEnabled;
    }

    /**
     * {@return optional log redaction flag; changing it requires team administrator access}
     */
    public Boolean redactAllEnvValuesInLogs() {
        return redactAllEnvValuesInLogs;
    }

    /**
     * {@return initial container URLs; omission differs from an explicitly empty list}
     */
    public List<ServiceContainerUrl> urls() {
        return urls;
    }

    /**
     * {@return initial tag names; omission differs from an explicitly empty list}
     */
    public List<String> tags() {
        return tags;
    }

    @Override
    public String toString() {
        return "CreateServiceRequest[content=redacted]";
    }

    /**
     * Mutable builder with a fixed source and no automatic deployment by default.
     */
    public static final class Builder {
        private final String type;
        private final String dockerComposeRaw;
        private boolean instantDeploy;
        private boolean forceDomainOverride;
        private String projectUuid;
        private String serverUuid;
        private String environmentUuid;
        private String environmentName;
        private String destinationUuid;
        private String name;
        private String description;
        private Boolean connectToDockerNetwork;
        private Boolean containerLabelEscapeEnabled;
        private Boolean redactAllEnvValuesInLogs;
        private List<ServiceContainerUrl> urls;
        private List<String> tags;

        private Builder(String type, String dockerComposeRaw) {
            this.type = type;
            this.dockerComposeRaw = dockerComposeRaw;
        }

        /**
         * Requests immediate deployment; this also requires the deploy token ability.
         *
         * @param value explicit deployment choice
         * @return this builder
         */
        public Builder instantDeploy(boolean value) {
            this.instantDeploy = value;
            return this;
        }

        /**
         * Allows the server to override conflicting domains.
         *
         * @param value explicit override choice
         * @return this builder
         */
        public Builder forceDomainOverride(boolean value) {
            this.forceDomainOverride = value;
            return this;
        }

        /**
         * Sets required project UUID.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder projectUuid(String value) {
            this.projectUuid = value;
            return this;
        }

        /**
         * Sets required server UUID.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder serverUuid(String value) {
            this.serverUuid = value;
            return this;
        }

        /**
         * Sets environment UUID; at least one environment selector is required.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder environmentUuid(String value) {
            this.environmentUuid = value;
            return this;
        }

        /**
         * Sets environment name; the server tries name before UUID.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder environmentName(String value) {
            this.environmentName = value;
            return this;
        }

        /**
         * Sets destination UUID; required by the server when multiple destinations exist.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder destinationUuid(String value) {
            this.destinationUuid = value;
            return this;
        }

        /**
         * Sets optional service name.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder name(String value) {
            this.name = value;
            return this;
        }

        /**
         * Sets optional description.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder description(String value) {
            this.description = value;
            return this;
        }

        /**
         * Sets optional predefined-network flag; some templates always connect.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder connectToDockerNetwork(Boolean value) {
            this.connectToDockerNetwork = value;
            return this;
        }

        /**
         * Sets optional label escaping flag; server default is true.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder containerLabelEscapeEnabled(Boolean value) {
            this.containerLabelEscapeEnabled = value;
            return this;
        }

        /**
         * Sets optional log redaction flag; changing it requires team administrator access.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder redactAllEnvValuesInLogs(Boolean value) {
            this.redactAllEnvValuesInLogs = value;
            return this;
        }

        /**
         * Sets initial container URLs; omission differs from an explicitly empty list.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder urls(List<ServiceContainerUrl> value) {
            this.urls = value;
            return this;
        }

        /**
         * Sets initial tag names; omission differs from an explicitly empty list.
         *
         * @param value supplied value
         * @return this builder
         */
        public Builder tags(List<String> value) {
            this.tags = value;
            return this;
        }

        /**
         * Validates placement and snapshots collections.
         *
         * @return immutable request
         * @throws IllegalArgumentException if required placement or supplied collection entries are invalid
         */
        public CreateServiceRequest build() {
            return new CreateServiceRequest(this);
        }

        @Override
        public String toString() {
            return "CreateServiceRequest.Builder[content=redacted]";
        }
    }
}
