package dev.joaoqueiroz.coolify4j.resource.database.backup;

import java.math.BigDecimal;
import java.util.List;

import dev.joaoqueiroz.coolify4j.internal.database.DatabaseValidation;

/**
 * Immutable supplied backup settings for creation or partial update. Creation
 * requires frequency; updates require at least one supplied field. Explicit null
 * is supported only for the nullable database selection and primary S3 UUID.
 * Omitted settings are not serialized. This request does not imply backup completion.
 */
public final class DatabaseBackupRequest {
    private final String frequency;
    private final Boolean enabled;
    private final Boolean saveS3;
    private final Boolean disableLocalBackup;
    private final Boolean dumpAll;
    private final Boolean backupNow;
    private final String databasesToBackup;
    private final String s3StorageUuid;
    private final List<String> s3StorageUuids;
    private final Integer databaseBackupRetentionAmountLocally;
    private final Integer databaseBackupRetentionDaysLocally;
    private final BigDecimal databaseBackupRetentionMaxStorageLocally;
    private final Integer databaseBackupRetentionAmountS3;
    private final Integer databaseBackupRetentionDaysS3;
    private final BigDecimal databaseBackupRetentionMaxStorageS3;
    private final Integer timeout;
    private final Integer missingBackupNotificationDays;
    private final boolean hasDatabasesToBackup;
    private final boolean hasS3StorageUuid;

    private DatabaseBackupRequest(Builder builder) {
        if (builder.frequency != null && builder.frequency.isBlank()) {
            throw new IllegalArgumentException("Backup frequency cannot be blank.");
        }
        DatabaseValidation.range(builder.databaseBackupRetentionAmountLocally, 0, Integer.MAX_VALUE);
        DatabaseValidation.range(builder.databaseBackupRetentionDaysLocally, 0, Integer.MAX_VALUE);
        DatabaseValidation.range(builder.databaseBackupRetentionAmountS3, 0, Integer.MAX_VALUE);
        DatabaseValidation.range(builder.databaseBackupRetentionDaysS3, 0, Integer.MAX_VALUE);
        DatabaseValidation.range(builder.timeout, 60, 36000);
        DatabaseValidation.range(builder.missingBackupNotificationDays, 0, 365);
        DatabaseValidation.nonnegative(builder.databaseBackupRetentionMaxStorageLocally);
        DatabaseValidation.nonnegative(builder.databaseBackupRetentionMaxStorageS3);
        if (Boolean.TRUE.equals(builder.disableLocalBackup) && Boolean.FALSE.equals(builder.saveS3)) {
            throw new IllegalArgumentException("Disabling local backups conflicts with disabling S3.");
        }
        boolean hasS3Destination = builder.s3StorageUuid != null
                || (builder.s3StorageUuids != null && !builder.s3StorageUuids.isEmpty());
        if (Boolean.TRUE.equals(builder.saveS3) && !hasS3Destination) {
            throw new IllegalArgumentException("Enabling S3 requires a supplied destination.");
        }
        if (builder.s3StorageUuid != null && builder.s3StorageUuids != null
                && !builder.s3StorageUuids.contains(builder.s3StorageUuid)) {
            throw new IllegalArgumentException("The primary S3 UUID must belong to the supplied destination list.");
        }
        if (builder.s3StorageUuids != null && builder.s3StorageUuids.stream().distinct().count()
                != builder.s3StorageUuids.size()) {
            throw new IllegalArgumentException("Backup S3 destinations must be distinct.");
        }
        this.frequency = builder.frequency;
        this.enabled = builder.enabled;
        this.saveS3 = builder.saveS3;
        this.disableLocalBackup = builder.disableLocalBackup;
        this.dumpAll = builder.dumpAll;
        this.backupNow = builder.backupNow;
        this.databasesToBackup = builder.databasesToBackup;
        this.s3StorageUuid = builder.s3StorageUuid;
        this.s3StorageUuids = DatabaseValidation.snapshot(builder.s3StorageUuids);
        this.databaseBackupRetentionAmountLocally = builder.databaseBackupRetentionAmountLocally;
        this.databaseBackupRetentionDaysLocally = builder.databaseBackupRetentionDaysLocally;
        this.databaseBackupRetentionMaxStorageLocally = builder.databaseBackupRetentionMaxStorageLocally;
        this.databaseBackupRetentionAmountS3 = builder.databaseBackupRetentionAmountS3;
        this.databaseBackupRetentionDaysS3 = builder.databaseBackupRetentionDaysS3;
        this.databaseBackupRetentionMaxStorageS3 = builder.databaseBackupRetentionMaxStorageS3;
        this.timeout = builder.timeout;
        this.missingBackupNotificationDays = builder.missingBackupNotificationDays;
        this.hasDatabasesToBackup = builder.hasDatabasesToBackup;
        this.hasS3StorageUuid = builder.hasS3StorageUuid;
        if (frequency == null
                && enabled == null
                && saveS3 == null
                && disableLocalBackup == null
                && dumpAll == null
                && backupNow == null
                && s3StorageUuids == null
                && databaseBackupRetentionAmountLocally == null
                && databaseBackupRetentionDaysLocally == null
                && databaseBackupRetentionMaxStorageLocally == null
                && databaseBackupRetentionAmountS3 == null
                && databaseBackupRetentionDaysS3 == null
                && databaseBackupRetentionMaxStorageS3 == null
                && timeout == null
                && missingBackupNotificationDays == null
                && !hasDatabasesToBackup && !hasS3StorageUuid) {
            throw new IllegalArgumentException("A backup request must supply at least one field.");
        }
    }

    /**
     * {@return a new mutable builder with all fields omitted}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@return supplied frequency, possibly null}
     */
    public String frequency() {
        return frequency;
    }

    /**
     * {@return supplied enabled, possibly null}
     */
    public Boolean enabled() {
        return enabled;
    }

    /**
     * {@return supplied saveS3, possibly null}
     */
    public Boolean saveS3() {
        return saveS3;
    }

    /**
     * {@return supplied disableLocalBackup, possibly null}
     */
    public Boolean disableLocalBackup() {
        return disableLocalBackup;
    }

    /**
     * {@return supplied dumpAll, possibly null}
     */
    public Boolean dumpAll() {
        return dumpAll;
    }

    /**
     * {@return supplied backupNow, possibly null}
     */
    public Boolean backupNow() {
        return backupNow;
    }

    /**
     * {@return supplied databasesToBackup, possibly null; consult its presence accessor}
     */
    public String databasesToBackup() {
        return databasesToBackup;
    }

    /**
     * {@return supplied s3StorageUuid, possibly null; consult its presence accessor}
     */
    public String s3StorageUuid() {
        return s3StorageUuid;
    }

    /**
     * {@return supplied s3StorageUuids, possibly null}
     */
    public List<String> s3StorageUuids() {
        return s3StorageUuids;
    }

    /**
     * {@return supplied databaseBackupRetentionAmountLocally, possibly null}
     */
    public Integer databaseBackupRetentionAmountLocally() {
        return databaseBackupRetentionAmountLocally;
    }

    /**
     * {@return supplied databaseBackupRetentionDaysLocally, possibly null}
     */
    public Integer databaseBackupRetentionDaysLocally() {
        return databaseBackupRetentionDaysLocally;
    }

    /**
     * {@return supplied databaseBackupRetentionMaxStorageLocally, possibly null}
     */
    public BigDecimal databaseBackupRetentionMaxStorageLocally() {
        return databaseBackupRetentionMaxStorageLocally;
    }

    /**
     * {@return supplied databaseBackupRetentionAmountS3, possibly null}
     */
    public Integer databaseBackupRetentionAmountS3() {
        return databaseBackupRetentionAmountS3;
    }

    /**
     * {@return supplied databaseBackupRetentionDaysS3, possibly null}
     */
    public Integer databaseBackupRetentionDaysS3() {
        return databaseBackupRetentionDaysS3;
    }

    /**
     * {@return supplied databaseBackupRetentionMaxStorageS3, possibly null}
     */
    public BigDecimal databaseBackupRetentionMaxStorageS3() {
        return databaseBackupRetentionMaxStorageS3;
    }

    /**
     * {@return supplied timeout, possibly null}
     */
    public Integer timeout() {
        return timeout;
    }

    /**
     * {@return supplied missingBackupNotificationDays, possibly null}
     */
    public Integer missingBackupNotificationDays() {
        return missingBackupNotificationDays;
    }

    /**
     * {@return whether database selection was explicitly supplied, including null}
     */
    public boolean hasDatabasesToBackup() {
        return hasDatabasesToBackup;
    }

    /**
     * {@return whether primary S3 UUID was explicitly supplied, including null}
     */
    public boolean hasS3StorageUuid() {
        return hasS3StorageUuid;
    }

    @Override
    public String toString() {
        return "DatabaseBackupRequest[content=redacted]";
    }

    /**
     * Mutable builder. Conditional requirements depending on existing schedule state remain server-side.
     */
    public static final class Builder {
        private String frequency;
        private Boolean enabled;
        private Boolean saveS3;
        private Boolean disableLocalBackup;
        private Boolean dumpAll;
        private Boolean backupNow;
        private String databasesToBackup;
        private String s3StorageUuid;
        private List<String> s3StorageUuids;
        private Integer databaseBackupRetentionAmountLocally;
        private Integer databaseBackupRetentionDaysLocally;
        private BigDecimal databaseBackupRetentionMaxStorageLocally;
        private Integer databaseBackupRetentionAmountS3;
        private Integer databaseBackupRetentionDaysS3;
        private BigDecimal databaseBackupRetentionMaxStorageS3;
        private Integer timeout;
        private Integer missingBackupNotificationDays;
        private boolean hasDatabasesToBackup;
        private boolean hasS3StorageUuid;

        private Builder() {
        }

        /**
         * Supplies frequency.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder frequency(String value) {
            this.frequency = value;
            return this;
        }

        /**
         * Supplies enabled.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder enabled(boolean value) {
            this.enabled = value;
            return this;
        }

        /**
         * Supplies saveS3.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder saveS3(boolean value) {
            this.saveS3 = value;
            return this;
        }

        /**
         * Supplies disableLocalBackup.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder disableLocalBackup(boolean value) {
            this.disableLocalBackup = value;
            return this;
        }

        /**
         * Supplies dumpAll.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder dumpAll(boolean value) {
            this.dumpAll = value;
            return this;
        }

        /**
         * Supplies backupNow; true also queues an immediate backup and requires deploy.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder backupNow(boolean value) {
            this.backupNow = value;
            return this;
        }

        /**
         * Supplies databasesToBackup.
         *
         * @param value supplied value, including explicit null
         * @return this builder
         */
        public Builder databasesToBackup(String value) {
            this.databasesToBackup = value;
            this.hasDatabasesToBackup = true;
            return this;
        }

        /**
         * Supplies s3StorageUuid.
         *
         * @param value supplied value, including explicit null
         * @return this builder
         */
        public Builder s3StorageUuid(String value) {
            this.s3StorageUuid = value;
            this.hasS3StorageUuid = true;
            return this;
        }

        /**
         * Supplies s3StorageUuids.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder s3StorageUuids(List<String> value) {
            this.s3StorageUuids = value;
            return this;
        }

        /**
         * Supplies databaseBackupRetentionAmountLocally.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder databaseBackupRetentionAmountLocally(Integer value) {
            this.databaseBackupRetentionAmountLocally = value;
            return this;
        }

        /**
         * Supplies databaseBackupRetentionDaysLocally.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder databaseBackupRetentionDaysLocally(Integer value) {
            this.databaseBackupRetentionDaysLocally = value;
            return this;
        }

        /**
         * Supplies databaseBackupRetentionMaxStorageLocally.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder databaseBackupRetentionMaxStorageLocally(BigDecimal value) {
            this.databaseBackupRetentionMaxStorageLocally = value;
            return this;
        }

        /**
         * Supplies databaseBackupRetentionAmountS3.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder databaseBackupRetentionAmountS3(Integer value) {
            this.databaseBackupRetentionAmountS3 = value;
            return this;
        }

        /**
         * Supplies databaseBackupRetentionDaysS3.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder databaseBackupRetentionDaysS3(Integer value) {
            this.databaseBackupRetentionDaysS3 = value;
            return this;
        }

        /**
         * Supplies databaseBackupRetentionMaxStorageS3.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder databaseBackupRetentionMaxStorageS3(BigDecimal value) {
            this.databaseBackupRetentionMaxStorageS3 = value;
            return this;
        }

        /**
         * Supplies timeout.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder timeout(Integer value) {
            this.timeout = value;
            return this;
        }

        /**
         * Supplies missingBackupNotificationDays.
         *
         * @param value value; null numeric/optional text values are omitted
         * @return this builder
         */
        public Builder missingBackupNotificationDays(Integer value) {
            this.missingBackupNotificationDays = value;
            return this;
        }

        /**
         * {@return immutable settings after local range and supplied-field validation}
         *
         * @throws IllegalArgumentException if the request is empty or supplied settings conflict
         */
        public DatabaseBackupRequest build() {
            return new DatabaseBackupRequest(this);
        }

        @Override
        public String toString() {
            return "DatabaseBackupRequest.Builder[content=redacted]";
        }
    }
}
