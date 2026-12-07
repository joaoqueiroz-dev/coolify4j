package dev.joaoqueiroz.coolify4j.exception;

/** A response could not be decoded under the operation's JSON contract. */
public final class CoolifySerializationException extends CoolifyException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates a safe decoding failure. Parser causes are intentionally omitted
     * because they may contain remote response values.
     */
    public CoolifySerializationException() {
        super("Coolify returned an invalid or unexpected JSON response.");
    }
}
