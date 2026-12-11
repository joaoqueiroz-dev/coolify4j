package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Explicit choices for database deletion. Even with all flags false, the database
 * record is deleted and remote cleanup is queued; this is not a dry run.
 *
 * @param deleteConfigurations    remove remote configuration
 * @param deleteVolumes           remove persistent volumes
 * @param dockerCleanup           allow conditional Docker cleanup
 * @param deleteConnectedNetworks remove connected networks
 * @param deleteBackups           remove database/storage backup archives locally and on S3
 */
public record DeleteDatabaseOptions(boolean deleteConfigurations, boolean deleteVolumes,
                                    boolean dockerCleanup, boolean deleteConnectedNetworks, boolean deleteBackups) {
    /**
     * {@return explicit false for every optional cleanup flag, without preventing database deletion}
     */
    public static DeleteDatabaseOptions defaults() {
        return new DeleteDatabaseOptions(false, false, false, false, false);
    }
}
