package dev.joaoqueiroz.coolify4j.resource.application.storage;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;

/**
 * Immutable create/replace schedule request. Omitted fields use upstream replacement
 * defaults, not PATCH semantics; timeout/notification omission follows server policy.
 * A frequency can be cron or a server-supported human expression.
 */
public final class StorageBackupScheduleRequest {
    private final String frequency;
    private final Boolean enabled;
    private final Boolean saveS3;
    private final Boolean disableLocalBackup;
    private final Boolean stopDuringBackup;
    private final String s3StorageUuid;
    private final List<String> s3StorageUuids;
    private final Integer retentionAmountLocally;
    private final Integer retentionDaysLocally;
    private final BigDecimal retentionMaxStorageLocally;
    private final Integer retentionAmountS3;
    private final Integer retentionDaysS3;
    private final BigDecimal retentionMaxStorageS3;
    private final Integer timeout;
    private final Integer missingBackupNotificationDays;

    private StorageBackupScheduleRequest(Builder builder) {
        StorageValidation.requiredText(builder.frequency);
        frequency = builder.frequency;
        enabled = builder.enabled;
        saveS3 = builder.saveS3;
        disableLocalBackup = builder.disableLocalBackup;
        stopDuringBackup = builder.stopDuringBackup;
        s3StorageUuid = builder.s3StorageUuid;
        s3StorageUuids = builder.s3StorageUuids == null ? null : List.copyOf(builder.s3StorageUuids);
        retentionAmountLocally = builder.retentionAmountLocally;
        retentionDaysLocally = builder.retentionDaysLocally;
        retentionMaxStorageLocally = builder.retentionMaxStorageLocally;
        retentionAmountS3 = builder.retentionAmountS3;
        retentionDaysS3 = builder.retentionDaysS3;
        retentionMaxStorageS3 = builder.retentionMaxStorageS3;
        timeout = builder.timeout;
        missingBackupNotificationDays = builder.missingBackupNotificationDays;
        checkRange(retentionAmountLocally, 0, 10000);
        checkRange(retentionAmountS3, 0, 10000);
        checkRange(retentionDaysLocally, 0, Integer.MAX_VALUE);
        checkRange(retentionDaysS3, 0, Integer.MAX_VALUE);
        checkRange(timeout, 60, 36000);
        checkRange(missingBackupNotificationDays, 0, 365);
        checkStorageLimit(retentionMaxStorageLocally);
        checkStorageLimit(retentionMaxStorageS3);
        if (s3StorageUuid != null) {
            StorageValidation.identifier(s3StorageUuid);
        }
        if (s3StorageUuids != null) {
            s3StorageUuids.forEach(StorageValidation::identifier);
            if (new HashSet<>(s3StorageUuids).size() != s3StorageUuids.size()) {
                throw new IllegalArgumentException("S3 destinations must be distinct.");
            }
        }
        if (Boolean.TRUE.equals(disableLocalBackup) && !Boolean.TRUE.equals(saveS3)) {
            throw new IllegalArgumentException("Disabling local backups requires S3 backups.");
        }
        if (Boolean.TRUE.equals(saveS3)) {
            if ((s3StorageUuids == null && s3StorageUuid == null)
                    || (s3StorageUuids != null && s3StorageUuids.isEmpty())) {
                throw new IllegalArgumentException("S3 backups require at least one destination.");
            }
            if (s3StorageUuids != null && s3StorageUuid != null && !s3StorageUuids.contains(s3StorageUuid)) {
                throw new IllegalArgumentException("Primary S3 destination must belong to the destination list.");
            }
        }
    }

    private static void checkRange(Integer value, int minimum, int maximum) {
        if (value != null && (value < minimum || value > maximum)) {
            throw new IllegalArgumentException("Backup schedule number is outside the supported range.");
        }
    }

    private static void checkStorageLimit(BigDecimal value) {
        if (value != null && (value.signum() < 0 || value.compareTo(new BigDecimal("9999999999")) > 0)) {
            throw new IllegalArgumentException("Backup storage limit is outside the supported range.");
        }
    }

    /**
     * Creates a mutable replacement builder.
     *
     * @param frequency nonblank server-supported schedule expression
     * @return new builder
     */
    public static Builder builder(String frequency) {
        return new Builder(frequency);
    }

    /**
     * {@return unchanged frequency}
     */
    public String frequency() {
        return frequency;
    }

    /**
     * {@return supplied enabled, or null when omitted}
     */
    public Boolean enabled() {
        return enabled;
    }

    /**
     * {@return supplied saveS3, or null when omitted}
     */
    public Boolean saveS3() {
        return saveS3;
    }

    /**
     * {@return supplied disableLocalBackup, or null when omitted}
     */
    public Boolean disableLocalBackup() {
        return disableLocalBackup;
    }

    /**
     * {@return supplied stopDuringBackup, or null when omitted}
     */
    public Boolean stopDuringBackup() {
        return stopDuringBackup;
    }

    /**
     * {@return supplied s3StorageUuid, or null when omitted}
     */
    public String s3StorageUuid() {
        return s3StorageUuid;
    }

    /**
     * {@return supplied s3StorageUuids, or null when omitted}
     */
    public List<String> s3StorageUuids() {
        return s3StorageUuids;
    }

    /**
     * {@return supplied retentionAmountLocally, or null when omitted}
     */
    public Integer retentionAmountLocally() {
        return retentionAmountLocally;
    }

    /**
     * {@return supplied retentionDaysLocally, or null when omitted}
     */
    public Integer retentionDaysLocally() {
        return retentionDaysLocally;
    }

    /**
     * {@return supplied retentionMaxStorageLocally, or null when omitted}
     */
    public BigDecimal retentionMaxStorageLocally() {
        return retentionMaxStorageLocally;
    }

    /**
     * {@return supplied retentionAmountS3, or null when omitted}
     */
    public Integer retentionAmountS3() {
        return retentionAmountS3;
    }

    /**
     * {@return supplied retentionDaysS3, or null when omitted}
     */
    public Integer retentionDaysS3() {
        return retentionDaysS3;
    }

    /**
     * {@return supplied retentionMaxStorageS3, or null when omitted}
     */
    public BigDecimal retentionMaxStorageS3() {
        return retentionMaxStorageS3;
    }

    /**
     * {@return supplied timeout, or null when omitted}
     */
    public Integer timeout() {
        return timeout;
    }

    /**
     * {@return supplied missingBackupNotificationDays, or null when omitted}
     */
    public Integer missingBackupNotificationDays() {
        return missingBackupNotificationDays;
    }

    @Override
    public String toString() {
        return "StorageBackupScheduleRequest[content=redacted]";
    }

    /**
     * Mutable, non-thread-safe replacement builder; list inputs are snapshotted.
     */
    public static final class Builder {
        private final String frequency;
        private Boolean enabled;
        private Boolean saveS3;
        private Boolean disableLocalBackup;
        private Boolean stopDuringBackup;
        private String s3StorageUuid;
        private List<String> s3StorageUuids;
        private Integer retentionAmountLocally;
        private Integer retentionDaysLocally;
        private BigDecimal retentionMaxStorageLocally;
        private Integer retentionAmountS3;
        private Integer retentionDaysS3;
        private BigDecimal retentionMaxStorageS3;
        private Integer timeout;
        private Integer missingBackupNotificationDays;

        private Builder(String frequency) {
            this.frequency = frequency;
        }

        /**
         * Supplies enabled; omission follows the server's replacement policy.
         *
         * @param enabled explicit value
         * @return this builder
         */
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /**
         * Supplies saveS3; omission follows the server's replacement policy.
         *
         * @param saveS3 explicit value
         * @return this builder
         */
        public Builder saveS3(boolean saveS3) {
            this.saveS3 = saveS3;
            return this;
        }

        /**
         * Supplies disableLocalBackup; omission follows the server's replacement policy.
         *
         * @param disableLocalBackup explicit value
         * @return this builder
         */
        public Builder disableLocalBackup(boolean disableLocalBackup) {
            this.disableLocalBackup = disableLocalBackup;
            return this;
        }

        /**
         * Supplies stopDuringBackup; omission follows the server's replacement policy.
         *
         * @param stopDuringBackup explicit value
         * @return this builder
         */
        public Builder stopDuringBackup(boolean stopDuringBackup) {
            this.stopDuringBackup = stopDuringBackup;
            return this;
        }

        /**
         * Supplies s3StorageUuid; omission follows the server's replacement policy.
         *
         * @param s3StorageUuid explicit value
         * @return this builder
         */
        public Builder s3StorageUuid(String s3StorageUuid) {
            this.s3StorageUuid = s3StorageUuid;
            return this;
        }

        /**
         * Supplies s3StorageUuids; omission follows the server's replacement policy.
         *
         * @param s3StorageUuids explicit value; no null entries
         * @return this builder
         */
        public Builder s3StorageUuids(List<String> s3StorageUuids) {
            this.s3StorageUuids = s3StorageUuids;
            return this;
        }

        /**
         * Supplies retentionAmountLocally; omission follows the server's replacement policy.
         *
         * @param retentionAmountLocally explicit value
         * @return this builder
         */
        public Builder retentionAmountLocally(Integer retentionAmountLocally) {
            this.retentionAmountLocally = retentionAmountLocally;
            return this;
        }

        /**
         * Supplies retentionDaysLocally; omission follows the server's replacement policy.
         *
         * @param retentionDaysLocally explicit value
         * @return this builder
         */
        public Builder retentionDaysLocally(Integer retentionDaysLocally) {
            this.retentionDaysLocally = retentionDaysLocally;
            return this;
        }

        /**
         * Supplies retentionMaxStorageLocally; omission follows the server's replacement policy.
         *
         * @param retentionMaxStorageLocally explicit value
         * @return this builder
         */
        public Builder retentionMaxStorageLocally(BigDecimal retentionMaxStorageLocally) {
            this.retentionMaxStorageLocally = retentionMaxStorageLocally;
            return this;
        }

        /**
         * Supplies retentionAmountS3; omission follows the server's replacement policy.
         *
         * @param retentionAmountS3 explicit value
         * @return this builder
         */
        public Builder retentionAmountS3(Integer retentionAmountS3) {
            this.retentionAmountS3 = retentionAmountS3;
            return this;
        }

        /**
         * Supplies retentionDaysS3; omission follows the server's replacement policy.
         *
         * @param retentionDaysS3 explicit value
         * @return this builder
         */
        public Builder retentionDaysS3(Integer retentionDaysS3) {
            this.retentionDaysS3 = retentionDaysS3;
            return this;
        }

        /**
         * Supplies retentionMaxStorageS3; omission follows the server's replacement policy.
         *
         * @param retentionMaxStorageS3 explicit value
         * @return this builder
         */
        public Builder retentionMaxStorageS3(BigDecimal retentionMaxStorageS3) {
            this.retentionMaxStorageS3 = retentionMaxStorageS3;
            return this;
        }

        /**
         * Supplies timeout; omission follows the server's replacement policy.
         *
         * @param timeout explicit value
         * @return this builder
         */
        public Builder timeout(Integer timeout) {
            this.timeout = timeout;
            return this;
        }

        /**
         * Supplies missingBackupNotificationDays; omission follows the server's replacement policy.
         *
         * @param missingBackupNotificationDays explicit value
         * @return this builder
         */
        public Builder missingBackupNotificationDays(Integer missingBackupNotificationDays) {
            this.missingBackupNotificationDays = missingBackupNotificationDays;
            return this;
        }

        /**
         * {@return validated immutable replacement}
         */
        public StorageBackupScheduleRequest build() {
            return new StorageBackupScheduleRequest(this);
        }

        @Override
        public String toString() {
            return "StorageBackupScheduleRequest.Builder[content=redacted]";
        }
    }
}
