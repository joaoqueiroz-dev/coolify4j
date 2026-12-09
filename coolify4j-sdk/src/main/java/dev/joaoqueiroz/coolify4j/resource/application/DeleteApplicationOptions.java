package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Explicit destructive cleanup choices. All SDK defaults are false, overriding
 * upstream's true defaults for configurations, volumes, networks and Docker cleanup.
 * Even all-false options delete application records and queue remote work.
 *
 * @param deleteConfigurations    remove remote configurations
 * @param deleteVolumes           remove volumes and data
 * @param dockerCleanup           request conditional server Docker cleanup
 * @param deleteConnectedNetworks remove connected networks
 * @param deleteBackups           remove server/S3 storage backups
 */
public record DeleteApplicationOptions(boolean deleteConfigurations, boolean deleteVolumes,
                                       boolean dockerCleanup, boolean deleteConnectedNetworks,
                                       boolean deleteBackups) {
    /**
     * {@return explicit all-false cleanup choices, not a dry run}
     */
    public static DeleteApplicationOptions defaults() {
        return new DeleteApplicationOptions(false, false, false, false, false);
    }
}
