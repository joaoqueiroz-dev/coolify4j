package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Immutable server registration payload. Values are sent without trimming.
 * IP/hostname and an existing team private-key UUID are required; null options are omitted.
 * Server validation, normalization, permissions, and side effects remain authoritative.
 */
public final class CreateServerRequest {
    private final String name;
    private final String description;
    private final String ip;
    private final Integer port;
    private final String user;
    private final String privateKeyUuid;
    private final ServerRole serverRole;
    private final Boolean instantValidate;
    private final ProxyType proxyType;
    private final String sshHostKey;

    private CreateServerRequest(Builder builder) {
        if (builder.ip == null || builder.ip.isBlank()) {
            throw new IllegalArgumentException("Server IP or hostname is required.");
        }
        if (builder.privateKeyUuid == null || builder.privateKeyUuid.isBlank()) {
            throw new IllegalArgumentException("Private key UUID is required.");
        }
        if (builder.port != null && (builder.port < 1 || builder.port > 65535)) {
            throw new IllegalArgumentException("SSH port must be between 1 and 65535.");
        }
        if (builder.name != null && builder.name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Server name cannot contain control characters.");
        }
        this.name = builder.name;
        this.description = builder.description;
        this.ip = builder.ip;
        this.port = builder.port;
        this.user = builder.user;
        this.privateKeyUuid = builder.privateKeyUuid;
        this.serverRole = builder.serverRole;
        this.instantValidate = builder.instantValidate;
        this.proxyType = builder.proxyType;
        this.sshHostKey = builder.sshHostKey;
    }

    /**
     * {@return a new mutable, non-thread-safe builder}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@return supplied name, possibly null}
     */
    public String name() {
        return name;
    }

    /**
     * {@return supplied description, possibly null}
     */
    public String description() {
        return description;
    }

    /**
     * {@return supplied ip, possibly null}
     */
    public String ip() {
        return ip;
    }

    /**
     * {@return supplied port, possibly null}
     */
    public Integer port() {
        return port;
    }

    /**
     * {@return supplied user, possibly null}
     */
    public String user() {
        return user;
    }

    /**
     * {@return supplied private_key_uuid, possibly null}
     */
    public String privateKeyUuid() {
        return privateKeyUuid;
    }

    /**
     * {@return supplied server_role, possibly null}
     */
    public ServerRole serverRole() {
        return serverRole;
    }

    /**
     * {@return supplied instant_validate, possibly null}
     */
    public Boolean instantValidate() {
        return instantValidate;
    }

    /**
     * {@return supplied proxy_type, possibly null}
     */
    public ProxyType proxyType() {
        return proxyType;
    }

    /**
     * {@return supplied ssh_host_key, possibly null}
     */
    public String sshHostKey() {
        return sshHostKey;
    }

    @Override
    public String toString() {
        return "CreateServerRequest[content=redacted]";
    }

    /**
     * Mutable builder; built requests retain independent snapshots.
     */
    public static final class Builder {
        private String name;
        private String description;
        private String ip;
        private Integer port;
        private String user;
        private String privateKeyUuid;
        private ServerRole serverRole;
        private Boolean instantValidate;
        private ProxyType proxyType;
        private String sshHostKey;

        private Builder() {
        }

        /**
         * Supplies name.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder name(String value) {
            this.name = value;
            return this;
        }

        /**
         * Supplies description.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder description(String value) {
            this.description = value;
            return this;
        }

        /**
         * Supplies ip.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder ip(String value) {
            this.ip = value;
            return this;
        }

        /**
         * Supplies port.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder port(Integer value) {
            this.port = value;
            return this;
        }

        /**
         * Supplies user.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder user(String value) {
            this.user = value;
            return this;
        }

        /**
         * Supplies private_key_uuid.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder privateKeyUuid(String value) {
            this.privateKeyUuid = value;
            return this;
        }

        /**
         * Supplies server_role.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder serverRole(ServerRole value) {
            this.serverRole = value;
            return this;
        }

        /**
         * Supplies instant_validate (may queue server validation).
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder instantValidate(Boolean value) {
            this.instantValidate = value;
            return this;
        }

        /**
         * Supplies proxy_type (a change may start a proxy).
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder proxyType(ProxyType value) {
            this.proxyType = value;
            return this;
        }

        /**
         * Supplies ssh_host_key.
         *
         * @param value optional value; null is omitted except for required ip/privateKeyUuid
         * @return this builder
         */
        public Builder sshHostKey(String value) {
            this.sshHostKey = value;
            return this;
        }

        /**
         * Creates an immutable snapshot after local validation.
         *
         * @return immutable request
         * @throws IllegalArgumentException if local requirements are not satisfied
         */
        public CreateServerRequest build() {
            return new CreateServerRequest(this);
        }

        @Override
        public String toString() {
            return "CreateServerRequest.Builder[content=redacted]";
        }
    }
}
