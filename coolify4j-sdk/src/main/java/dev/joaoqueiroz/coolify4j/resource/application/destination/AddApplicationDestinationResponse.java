package dev.joaoqueiroz.coolify4j.resource.application.destination;

/**
 * Immutable attachment acknowledgement; no deployment is implied.
 *
 * @param message server acknowledgement
 * @param uuid    attached destination identifier
 */
public record AddApplicationDestinationResponse(String message, String uuid) {
    /**
     * Requires the acknowledgement and destination identity supplied by the verified endpoint.
     *
     * @param message nonblank acknowledgement
     * @param uuid    attached destination identifier
     */
    public AddApplicationDestinationResponse {
        DestinationValidation.message(message);
        DestinationValidation.identifier(uuid);
    }

    @Override
    public String toString() {
        return "AddApplicationDestinationResponse[content=redacted]";
    }
}
