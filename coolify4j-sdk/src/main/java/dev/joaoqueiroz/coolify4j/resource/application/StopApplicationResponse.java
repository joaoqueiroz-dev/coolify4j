package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Queued-operation acknowledgement, not proof of remote completion.
 *
 * @param message server acknowledgement
 */
public record StopApplicationResponse(String message) {
    /**
     * Validates acknowledgement.
     *
     * @param message nonblank server message
     */
    public StopApplicationResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Application operation acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "StopApplicationResponse[content=redacted]";
    }
}
