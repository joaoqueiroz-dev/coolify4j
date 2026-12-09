package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Explicit start/deployment choices; does not guarantee immediate completion.
 *
 * @param force         force rebuild
 * @param instantDeploy bypass normal queue questions as interpreted by Coolify
 */
public record StartApplicationOptions(boolean force, boolean instantDeploy) {
    /**
     * {@return force=false and instantDeploy=false}
     */
    public static StartApplicationOptions defaults() {
        return new StartApplicationOptions(false, false);
    }
}
