package dev.joaoqueiroz.coolify4j.resource.service;

/**
 * Explicit stop cleanup choice.
 *
 * @param dockerCleanup request threshold-based Docker cleanup, subject to server cooldown
 */
public record StopServiceOptions(boolean dockerCleanup) {
    /**
     * {@return cleanup disabled, overriding the upstream default of true}
     */
    public static StopServiceOptions defaults() {
        return new StopServiceOptions(false);
    }
}
