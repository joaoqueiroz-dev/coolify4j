package dev.joaoqueiroz.coolify4j.exception;

/**
 * A request or response could not be processed under the operation's JSON contract.
 */
public final class CoolifySerializationException extends CoolifyException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates a safe JSON-processing failure. Parser causes are intentionally omitted
     * because they may contain remote response values.
     */
    public CoolifySerializationException() {
        super("Could not process JSON for the Coolify operation.");
    }
}
