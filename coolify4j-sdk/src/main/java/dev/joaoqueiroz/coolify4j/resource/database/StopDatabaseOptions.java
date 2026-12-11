package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Explicit optional cleanup during a database stop.
 *
 * @param dockerCleanup allow server-side conditional Docker cleanup
 */
public record StopDatabaseOptions(boolean dockerCleanup) {
    /**
     * {@return stop options disabling conditional Docker cleanup}
     */
    public static StopDatabaseOptions defaults() {
        return new StopDatabaseOptions(false);
    }
}
