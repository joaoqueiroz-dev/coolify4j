package dev.joaoqueiroz.coolify4j.exception;

/**
 * Base unchecked exception for SDK execution failures.
 */
public class CoolifyException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception with a safe diagnostic.
     *
     * @param message safe message, without credentials or response content
     */
    public CoolifyException(String message) {
        super(message);
    }

    /**
     * Creates an exception retaining a safe original transport cause.
     *
     * @param message safe diagnostic
     * @param cause   original cause
     */
    public CoolifyException(String message, Throwable cause) {
        super(message, cause);
    }
}
