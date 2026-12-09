package dev.joaoqueiroz.coolify4j.resource.application.tag;

/**
 * Immutable server acknowledgement of tag association removal.
 *
 * @param message required server acknowledgement
 */
public record RemoveApplicationTagResponse(String message) {
    /**
     * Validates the acknowledgement without interpreting server prose as an operation status.
     *
     * @param message nonblank acknowledgement
     */
    public RemoveApplicationTagResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Application tag removal acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "RemoveApplicationTagResponse[content=redacted]";
    }
}
