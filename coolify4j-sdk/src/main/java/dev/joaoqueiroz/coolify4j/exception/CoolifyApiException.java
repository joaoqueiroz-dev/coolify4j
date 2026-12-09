package dev.joaoqueiroz.coolify4j.exception;

/**
 * An HTTP response that did not match the operation's expected success status.
 */
public final class CoolifyApiException extends CoolifyException {
    private static final long serialVersionUID = 1L;
    /**
     * Received HTTP status, without response content.
     *
     * @serial
     */
    private final int statusCode;

    /**
     * Creates an HTTP failure without storing response content or headers.
     *
     * @param statusCode received HTTP status
     */
    public CoolifyApiException(int statusCode) {
        super("Coolify returned HTTP status " + statusCode + ".");
        this.statusCode = statusCode;
    }

    /**
     * Returns the HTTP status, including redirects which the SDK does not follow.
     *
     * @return HTTP status
     */
    public int statusCode() {
        return statusCode;
    }
}
