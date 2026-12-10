package dev.joaoqueiroz.coolify4j.resource.service;

/**
 * Explicit cleanup choices. Every call still deletes the Coolify service record and queues Docker resource removal.
 * False flags do not preserve the service or guarantee recovery; an unreachable server may leave remote resources.
 *
 * @param deleteConfigurations    remove configuration files
 * @param deleteVolumes           remove associated volumes and their data
 * @param dockerCleanup           request threshold-based Docker cleanup (subject to server cooldown)
 * @param deleteConnectedNetworks remove connected networks
 * @param deleteBackups           remove associated backups
 */
public record DeleteServiceOptions(boolean deleteConfigurations, boolean deleteVolumes, boolean dockerCleanup,
                                   boolean deleteConnectedNetworks, boolean deleteBackups) {
    /**
     * {@return all optional cleanup flags false; the service itself is still deleted}
     */
    public static DeleteServiceOptions defaults() {
        return new DeleteServiceOptions(false, false, false, false, false);
    }
}
