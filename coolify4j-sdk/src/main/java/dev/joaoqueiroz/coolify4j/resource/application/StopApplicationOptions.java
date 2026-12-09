package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Stop choices.
 *
 * @param dockerCleanup request conditional Docker cleanup; SDK default is false rather than upstream true
 */
public record StopApplicationOptions(boolean dockerCleanup) {
    /**
     * {@return cleanup disabled; stopping still affects remote containers}
     */
    public static StopApplicationOptions defaults() {
        return new StopApplicationOptions(false);
    }
}
