package dev.joaoqueiroz.coolify4j.resource.log;

/**
 * Immutable runtime-log snapshot, not a stream or completion signal. Coolify may sanitize values and remove ANSI
 * colors; the SDK preserves returned text unchanged. Content can still be sensitive, so use the explicit accessor
 * only where disclosure is intended. No secure erasure of in-memory strings is promised.
 *
 * @param logs required server text; an empty string is a valid snapshot
 */
public record RuntimeLogs(String logs) {
    /**
     * Requires the logs property without inventing an empty result for a malformed response.
     *
     * @param logs required text, possibly empty
     */
    public RuntimeLogs {
        if (logs == null) {
            throw new IllegalArgumentException("Runtime log text is required.");
        }
    }

    @Override
    public String toString() {
        return "RuntimeLogs[content=redacted]";
    }
}
