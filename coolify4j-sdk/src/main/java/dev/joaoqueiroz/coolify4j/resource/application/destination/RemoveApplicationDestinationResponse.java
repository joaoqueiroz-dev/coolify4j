package dev.joaoqueiroz.coolify4j.resource.application.destination;

/**
 * Immutable additional-association detachment acknowledgement; the destination itself is retained.
 *
 * @param message server acknowledgement
 */
public record RemoveApplicationDestinationResponse(String message) {
    /**
     * Requires a nonblank acknowledgement.
     *
     * @param message server acknowledgement
     */
    public RemoveApplicationDestinationResponse {
        DestinationValidation.message(message);
    }

    @Override
    public String toString() {
        return "RemoveApplicationDestinationResponse[content=redacted]";
    }
}
