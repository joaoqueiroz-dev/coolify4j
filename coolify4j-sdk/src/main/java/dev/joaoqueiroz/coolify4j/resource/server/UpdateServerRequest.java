package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Immutable partial update payload. Values are sent without trimming.
 * Unset fields are omitted; explicit null is sent unchanged.
 * Server validation, normalization, permissions, and side effects remain authoritative.
 */
public final class UpdateServerRequest {
    private final String name;
    private final boolean hasName;
    private final String description;
    private final boolean hasDescription;
    private final String ip;
    private final boolean hasIp;
    private final Integer port;
    private final boolean hasPort;
    private final String user;
    private final boolean hasUser;
    private final String privateKeyUuid;
    private final boolean hasPrivateKeyUuid;
    private final ServerRole serverRole;
    private final boolean hasServerRole;
    private final Boolean instantValidate;
    private final boolean hasInstantValidate;
    private final ProxyType proxyType;
    private final boolean hasProxyType;
    private final Integer concurrentBuilds;
    private final boolean hasConcurrentBuilds;
    private final Integer dynamicTimeoutSeconds;
    private final boolean hasDynamicTimeoutSeconds;
    private final Integer deploymentQueueLimit;
    private final boolean hasDeploymentQueueLimit;
    private final Integer diskUsageNotificationThreshold;
    private final boolean hasDiskUsageNotificationThreshold;
    private final String diskUsageCheckFrequency;
    private final boolean hasDiskUsageCheckFrequency;
    private final Integer diskUsageNotificationIntervalHours;
    private final boolean hasDiskUsageNotificationIntervalHours;
    private final Integer connectionTimeoutSeconds;
    private final boolean hasConnectionTimeoutSeconds;
    private final Boolean terminalEnabled;
    private final boolean hasTerminalEnabled;
    private final String wildcardDomain;
    private final boolean hasWildcardDomain;
    private final String publicIpv4;
    private final boolean hasPublicIpv4;
    private final String publicIpv6;
    private final boolean hasPublicIpv6;
    private final String serverTimezone;
    private final boolean hasServerTimezone;
    private final Integer backupCompressionCpuPercentage;
    private final boolean hasBackupCompressionCpuPercentage;

    private UpdateServerRequest(Builder builder) {
        if (!(builder.hasName || builder.hasDescription || builder.hasIp || builder.hasPort || builder.hasUser || builder.hasPrivateKeyUuid || builder.hasServerRole || builder.hasInstantValidate || builder.hasProxyType || builder.hasConcurrentBuilds || builder.hasDynamicTimeoutSeconds || builder.hasDeploymentQueueLimit || builder.hasDiskUsageNotificationThreshold || builder.hasDiskUsageCheckFrequency || builder.hasDiskUsageNotificationIntervalHours || builder.hasConnectionTimeoutSeconds || builder.hasTerminalEnabled || builder.hasWildcardDomain || builder.hasPublicIpv4 || builder.hasPublicIpv6 || builder.hasServerTimezone || builder.hasBackupCompressionCpuPercentage)) {
            throw new IllegalArgumentException("At least one server update field is required.");
        }
        if (builder.port != null && (builder.port < 1 || builder.port > 65535)) {
            throw new IllegalArgumentException("SSH port must be between 1 and 65535.");
        }
        if (builder.name != null && builder.name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Server name cannot contain control characters.");
        }
        this.name = builder.name;
        this.hasName = builder.hasName;
        this.description = builder.description;
        this.hasDescription = builder.hasDescription;
        this.ip = builder.ip;
        this.hasIp = builder.hasIp;
        this.port = builder.port;
        this.hasPort = builder.hasPort;
        this.user = builder.user;
        this.hasUser = builder.hasUser;
        this.privateKeyUuid = builder.privateKeyUuid;
        this.hasPrivateKeyUuid = builder.hasPrivateKeyUuid;
        this.serverRole = builder.serverRole;
        this.hasServerRole = builder.hasServerRole;
        this.instantValidate = builder.instantValidate;
        this.hasInstantValidate = builder.hasInstantValidate;
        this.proxyType = builder.proxyType;
        this.hasProxyType = builder.hasProxyType;
        this.concurrentBuilds = builder.concurrentBuilds;
        this.hasConcurrentBuilds = builder.hasConcurrentBuilds;
        this.dynamicTimeoutSeconds = builder.dynamicTimeoutSeconds;
        this.hasDynamicTimeoutSeconds = builder.hasDynamicTimeoutSeconds;
        this.deploymentQueueLimit = builder.deploymentQueueLimit;
        this.hasDeploymentQueueLimit = builder.hasDeploymentQueueLimit;
        this.diskUsageNotificationThreshold = builder.diskUsageNotificationThreshold;
        this.hasDiskUsageNotificationThreshold = builder.hasDiskUsageNotificationThreshold;
        this.diskUsageCheckFrequency = builder.diskUsageCheckFrequency;
        this.hasDiskUsageCheckFrequency = builder.hasDiskUsageCheckFrequency;
        this.diskUsageNotificationIntervalHours = builder.diskUsageNotificationIntervalHours;
        this.hasDiskUsageNotificationIntervalHours = builder.hasDiskUsageNotificationIntervalHours;
        this.connectionTimeoutSeconds = builder.connectionTimeoutSeconds;
        this.hasConnectionTimeoutSeconds = builder.hasConnectionTimeoutSeconds;
        this.terminalEnabled = builder.terminalEnabled;
        this.hasTerminalEnabled = builder.hasTerminalEnabled;
        this.wildcardDomain = builder.wildcardDomain;
        this.hasWildcardDomain = builder.hasWildcardDomain;
        this.publicIpv4 = builder.publicIpv4;
        this.hasPublicIpv4 = builder.hasPublicIpv4;
        this.publicIpv6 = builder.publicIpv6;
        this.hasPublicIpv6 = builder.hasPublicIpv6;
        this.serverTimezone = builder.serverTimezone;
        this.hasServerTimezone = builder.hasServerTimezone;
        this.backupCompressionCpuPercentage = builder.backupCompressionCpuPercentage;
        this.hasBackupCompressionCpuPercentage = builder.hasBackupCompressionCpuPercentage;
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
     * {@return whether name was explicitly supplied, including null}
     */
    public boolean hasName() {
        return hasName;
    }

    /**
     * {@return supplied description, possibly null}
     */
    public String description() {
        return description;
    }

    /**
     * {@return whether description was explicitly supplied, including null}
     */
    public boolean hasDescription() {
        return hasDescription;
    }

    /**
     * {@return supplied ip, possibly null}
     */
    public String ip() {
        return ip;
    }

    /**
     * {@return whether ip was explicitly supplied, including null}
     */
    public boolean hasIp() {
        return hasIp;
    }

    /**
     * {@return supplied port, possibly null}
     */
    public Integer port() {
        return port;
    }

    /**
     * {@return whether port was explicitly supplied, including null}
     */
    public boolean hasPort() {
        return hasPort;
    }

    /**
     * {@return supplied user, possibly null}
     */
    public String user() {
        return user;
    }

    /**
     * {@return whether user was explicitly supplied, including null}
     */
    public boolean hasUser() {
        return hasUser;
    }

    /**
     * {@return supplied private_key_uuid, possibly null}
     */
    public String privateKeyUuid() {
        return privateKeyUuid;
    }

    /**
     * {@return whether private_key_uuid was explicitly supplied, including null}
     */
    public boolean hasPrivateKeyUuid() {
        return hasPrivateKeyUuid;
    }

    /**
     * {@return supplied server_role, possibly null}
     */
    public ServerRole serverRole() {
        return serverRole;
    }

    /**
     * {@return whether server_role was explicitly supplied, including null}
     */
    public boolean hasServerRole() {
        return hasServerRole;
    }

    /**
     * {@return supplied instant_validate, possibly null}
     */
    public Boolean instantValidate() {
        return instantValidate;
    }

    /**
     * {@return whether instant_validate was explicitly supplied, including null}
     */
    public boolean hasInstantValidate() {
        return hasInstantValidate;
    }

    /**
     * {@return supplied proxy_type, possibly null}
     */
    public ProxyType proxyType() {
        return proxyType;
    }

    /**
     * {@return whether proxy_type was explicitly supplied, including null}
     */
    public boolean hasProxyType() {
        return hasProxyType;
    }

    /**
     * {@return supplied concurrent_builds, possibly null}
     */
    public Integer concurrentBuilds() {
        return concurrentBuilds;
    }

    /**
     * {@return whether concurrent_builds was explicitly supplied, including null}
     */
    public boolean hasConcurrentBuilds() {
        return hasConcurrentBuilds;
    }

    /**
     * {@return supplied dynamic_timeout, possibly null}
     */
    public Integer dynamicTimeoutSeconds() {
        return dynamicTimeoutSeconds;
    }

    /**
     * {@return whether dynamic_timeout was explicitly supplied, including null}
     */
    public boolean hasDynamicTimeoutSeconds() {
        return hasDynamicTimeoutSeconds;
    }

    /**
     * {@return supplied deployment_queue_limit, possibly null}
     */
    public Integer deploymentQueueLimit() {
        return deploymentQueueLimit;
    }

    /**
     * {@return whether deployment_queue_limit was explicitly supplied, including null}
     */
    public boolean hasDeploymentQueueLimit() {
        return hasDeploymentQueueLimit;
    }

    /**
     * {@return supplied server_disk_usage_notification_threshold, possibly null}
     */
    public Integer diskUsageNotificationThreshold() {
        return diskUsageNotificationThreshold;
    }

    /**
     * {@return whether server_disk_usage_notification_threshold was explicitly supplied, including null}
     */
    public boolean hasDiskUsageNotificationThreshold() {
        return hasDiskUsageNotificationThreshold;
    }

    /**
     * {@return supplied server_disk_usage_check_frequency, possibly null}
     */
    public String diskUsageCheckFrequency() {
        return diskUsageCheckFrequency;
    }

    /**
     * {@return whether server_disk_usage_check_frequency was explicitly supplied, including null}
     */
    public boolean hasDiskUsageCheckFrequency() {
        return hasDiskUsageCheckFrequency;
    }

    /**
     * {@return supplied server_disk_usage_notification_interval_hours, possibly null}
     */
    public Integer diskUsageNotificationIntervalHours() {
        return diskUsageNotificationIntervalHours;
    }

    /**
     * {@return whether server_disk_usage_notification_interval_hours was explicitly supplied, including null}
     */
    public boolean hasDiskUsageNotificationIntervalHours() {
        return hasDiskUsageNotificationIntervalHours;
    }

    /**
     * {@return supplied connection_timeout, possibly null}
     */
    public Integer connectionTimeoutSeconds() {
        return connectionTimeoutSeconds;
    }

    /**
     * {@return whether connection_timeout was explicitly supplied, including null}
     */
    public boolean hasConnectionTimeoutSeconds() {
        return hasConnectionTimeoutSeconds;
    }

    /**
     * {@return supplied is_terminal_enabled, possibly null}
     */
    public Boolean terminalEnabled() {
        return terminalEnabled;
    }

    /**
     * {@return whether is_terminal_enabled was explicitly supplied, including null}
     */
    public boolean hasTerminalEnabled() {
        return hasTerminalEnabled;
    }

    /**
     * {@return supplied wildcard_domain, possibly null}
     */
    public String wildcardDomain() {
        return wildcardDomain;
    }

    /**
     * {@return whether wildcard_domain was explicitly supplied, including null}
     */
    public boolean hasWildcardDomain() {
        return hasWildcardDomain;
    }

    /**
     * {@return supplied public_ipv4, possibly null}
     */
    public String publicIpv4() {
        return publicIpv4;
    }

    /**
     * {@return whether public_ipv4 was explicitly supplied, including null}
     */
    public boolean hasPublicIpv4() {
        return hasPublicIpv4;
    }

    /**
     * {@return supplied public_ipv6, possibly null}
     */
    public String publicIpv6() {
        return publicIpv6;
    }

    /**
     * {@return whether public_ipv6 was explicitly supplied, including null}
     */
    public boolean hasPublicIpv6() {
        return hasPublicIpv6;
    }

    /**
     * {@return supplied server_timezone, possibly null}
     */
    public String serverTimezone() {
        return serverTimezone;
    }

    /**
     * {@return whether server_timezone was explicitly supplied, including null}
     */
    public boolean hasServerTimezone() {
        return hasServerTimezone;
    }

    /**
     * {@return supplied backup_compression_cpu_percentage, possibly null}
     */
    public Integer backupCompressionCpuPercentage() {
        return backupCompressionCpuPercentage;
    }

    /**
     * {@return whether backup_compression_cpu_percentage was explicitly supplied, including null}
     */
    public boolean hasBackupCompressionCpuPercentage() {
        return hasBackupCompressionCpuPercentage;
    }

    @Override
    public String toString() {
        return "UpdateServerRequest[content=redacted]";
    }

    /**
     * Mutable builder; built requests retain independent snapshots.
     */
    public static final class Builder {
        private String name;
        private boolean hasName;
        private String description;
        private boolean hasDescription;
        private String ip;
        private boolean hasIp;
        private Integer port;
        private boolean hasPort;
        private String user;
        private boolean hasUser;
        private String privateKeyUuid;
        private boolean hasPrivateKeyUuid;
        private ServerRole serverRole;
        private boolean hasServerRole;
        private Boolean instantValidate;
        private boolean hasInstantValidate;
        private ProxyType proxyType;
        private boolean hasProxyType;
        private Integer concurrentBuilds;
        private boolean hasConcurrentBuilds;
        private Integer dynamicTimeoutSeconds;
        private boolean hasDynamicTimeoutSeconds;
        private Integer deploymentQueueLimit;
        private boolean hasDeploymentQueueLimit;
        private Integer diskUsageNotificationThreshold;
        private boolean hasDiskUsageNotificationThreshold;
        private String diskUsageCheckFrequency;
        private boolean hasDiskUsageCheckFrequency;
        private Integer diskUsageNotificationIntervalHours;
        private boolean hasDiskUsageNotificationIntervalHours;
        private Integer connectionTimeoutSeconds;
        private boolean hasConnectionTimeoutSeconds;
        private Boolean terminalEnabled;
        private boolean hasTerminalEnabled;
        private String wildcardDomain;
        private boolean hasWildcardDomain;
        private String publicIpv4;
        private boolean hasPublicIpv4;
        private String publicIpv6;
        private boolean hasPublicIpv6;
        private String serverTimezone;
        private boolean hasServerTimezone;
        private Integer backupCompressionCpuPercentage;
        private boolean hasBackupCompressionCpuPercentage;

        private Builder() {
        }

        /**
         * Supplies name.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder name(String value) {
            this.name = value;
            this.hasName = true;
            return this;
        }

        /**
         * Supplies description.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder description(String value) {
            this.description = value;
            this.hasDescription = true;
            return this;
        }

        /**
         * Supplies ip.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder ip(String value) {
            this.ip = value;
            this.hasIp = true;
            return this;
        }

        /**
         * Supplies port.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder port(Integer value) {
            this.port = value;
            this.hasPort = true;
            return this;
        }

        /**
         * Supplies user.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder user(String value) {
            this.user = value;
            this.hasUser = true;
            return this;
        }

        /**
         * Supplies private_key_uuid.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder privateKeyUuid(String value) {
            this.privateKeyUuid = value;
            this.hasPrivateKeyUuid = true;
            return this;
        }

        /**
         * Supplies server_role.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder serverRole(ServerRole value) {
            this.serverRole = value;
            this.hasServerRole = true;
            return this;
        }

        /**
         * Supplies instant_validate (may queue server validation).
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder instantValidate(Boolean value) {
            this.instantValidate = value;
            this.hasInstantValidate = true;
            return this;
        }

        /**
         * Supplies proxy_type (a change may start a proxy).
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder proxyType(ProxyType value) {
            this.proxyType = value;
            this.hasProxyType = true;
            return this;
        }

        /**
         * Supplies concurrent_builds.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder concurrentBuilds(Integer value) {
            this.concurrentBuilds = value;
            this.hasConcurrentBuilds = true;
            return this;
        }

        /**
         * Supplies dynamic_timeout.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder dynamicTimeoutSeconds(Integer value) {
            this.dynamicTimeoutSeconds = value;
            this.hasDynamicTimeoutSeconds = true;
            return this;
        }

        /**
         * Supplies deployment_queue_limit.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder deploymentQueueLimit(Integer value) {
            this.deploymentQueueLimit = value;
            this.hasDeploymentQueueLimit = true;
            return this;
        }

        /**
         * Supplies server_disk_usage_notification_threshold.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder diskUsageNotificationThreshold(Integer value) {
            this.diskUsageNotificationThreshold = value;
            this.hasDiskUsageNotificationThreshold = true;
            return this;
        }

        /**
         * Supplies server_disk_usage_check_frequency.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder diskUsageCheckFrequency(String value) {
            this.diskUsageCheckFrequency = value;
            this.hasDiskUsageCheckFrequency = true;
            return this;
        }

        /**
         * Supplies server_disk_usage_notification_interval_hours.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder diskUsageNotificationIntervalHours(Integer value) {
            this.diskUsageNotificationIntervalHours = value;
            this.hasDiskUsageNotificationIntervalHours = true;
            return this;
        }

        /**
         * Supplies connection_timeout.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder connectionTimeoutSeconds(Integer value) {
            this.connectionTimeoutSeconds = value;
            this.hasConnectionTimeoutSeconds = true;
            return this;
        }

        /**
         * Supplies is_terminal_enabled.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder terminalEnabled(Boolean value) {
            this.terminalEnabled = value;
            this.hasTerminalEnabled = true;
            return this;
        }

        /**
         * Supplies wildcard_domain.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder wildcardDomain(String value) {
            this.wildcardDomain = value;
            this.hasWildcardDomain = true;
            return this;
        }

        /**
         * Supplies public_ipv4.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder publicIpv4(String value) {
            this.publicIpv4 = value;
            this.hasPublicIpv4 = true;
            return this;
        }

        /**
         * Supplies public_ipv6.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder publicIpv6(String value) {
            this.publicIpv6 = value;
            this.hasPublicIpv6 = true;
            return this;
        }

        /**
         * Supplies server_timezone.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder serverTimezone(String value) {
            this.serverTimezone = value;
            this.hasServerTimezone = true;
            return this;
        }

        /**
         * Supplies backup_compression_cpu_percentage.
         *
         * @param value new value or explicit null; server rules apply
         * @return this builder
         */
        public Builder backupCompressionCpuPercentage(Integer value) {
            this.backupCompressionCpuPercentage = value;
            this.hasBackupCompressionCpuPercentage = true;
            return this;
        }

        /**
         * Creates an immutable snapshot after local validation.
         *
         * @return immutable request
         * @throws IllegalArgumentException if local requirements are not satisfied
         */
        public UpdateServerRequest build() {
            return new UpdateServerRequest(this);
        }

        @Override
        public String toString() {
            return "UpdateServerRequest.Builder[content=redacted]";
        }
    }
}
