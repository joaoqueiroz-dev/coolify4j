package dev.joaoqueiroz.coolify4j.resource.service;

/**
 * Explicit image-pull choice for restart.
 *
 * @param latest pull the latest images before restarting
 */
public record RestartServiceOptions(boolean latest) {
    /**
     * {@return no latest-image pull requested}
     */
    public static RestartServiceOptions defaults() {
        return new RestartServiceOptions(false);
    }
}
