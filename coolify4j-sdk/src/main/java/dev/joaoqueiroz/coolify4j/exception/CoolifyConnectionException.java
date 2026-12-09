package dev.joaoqueiroz.coolify4j.exception;

/**
 * Communication failure, timeout, or interruption; HTTP status is unavailable.
 */
public final class CoolifyConnectionException extends CoolifyException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates a transport failure preserving its original cause.
     *
     * @param message safe diagnostic
     * @param cause   original transport cause
     */
    public CoolifyConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
