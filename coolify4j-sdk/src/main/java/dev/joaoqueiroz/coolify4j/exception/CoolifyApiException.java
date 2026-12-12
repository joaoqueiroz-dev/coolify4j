package dev.joaoqueiroz.coolify4j.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An HTTP response that did not match the operation's expected success status.
 *
 * <p>The exception message and stack trace contain only the status. Explicit
 * diagnostic accessors can return untrusted, sensitive server text. Do not log
 * or display those values without an application-specific review. Diagnostics
 * are transient and are not preserved by Java serialization.
 */
public final class CoolifyApiException extends CoolifyException {
    private static final long serialVersionUID = 1L;

    /**
     * Received HTTP status, without response content.
     *
     * @serial
     */
    private final int statusCode;

    private final transient String apiMessage;
    private final transient Map<String, List<String>> validationErrors;

    /**
     * Creates an HTTP failure without storing response content or headers.
     *
     * @param statusCode received HTTP status
     */
    public CoolifyApiException(int statusCode) {
        this(statusCode, null, Map.of());
    }

    /**
     * Creates an HTTP failure with optional structured server diagnostics.
     * Diagnostics are defensively copied, excluded from exception text and Java
     * serialization, and may contain sensitive values echoed by the server.
     *
     * @param statusCode       received HTTP status
     * @param apiMessage       optional untrusted server message, or null
     * @param validationErrors non-null field names and non-null lists of messages
     */
    public CoolifyApiException(int statusCode, String apiMessage, Map<String, List<String>> validationErrors) {
        super("Coolify returned HTTP status " + statusCode + ".");
        this.statusCode = statusCode;
        this.apiMessage = apiMessage;
        Map<String, List<String>> errors = new LinkedHashMap<>();
        validationErrors.forEach((field, messages) -> {
            if (field == null) {
                throw new IllegalArgumentException("Validation field names must not be null.");
            }
            errors.put(field, List.copyOf(messages));
        });
        this.validationErrors = Collections.unmodifiableMap(errors);
    }

    /**
     * Returns the HTTP status, including redirects which the SDK does not follow.
     *
     * @return HTTP status
     */
    public int statusCode() {
        return statusCode;
    }

    /**
     * Returns the server's string {@code message}, when available. It is not
     * sanitized and may echo sensitive input; do not log or display it blindly.
     * It is null after Java deserialization or when no supported message exists.
     *
     * @return potentially sensitive remote text, or null
     */
    public String apiMessage() {
        return apiMessage;
    }

    /**
     * Returns immutable field errors from the server's {@code errors} object.
     * Keys and messages are untrusted and may contain sensitive values. They are
     * excluded from exception text and Java serialization, but explicit access
     * transfers responsibility for safe handling to the caller.
     *
     * @return immutable field-to-message lists, empty when unavailable
     */
    public Map<String, List<String>> validationErrors() {
        return validationErrors == null ? Map.of() : validationErrors;
    }
}
