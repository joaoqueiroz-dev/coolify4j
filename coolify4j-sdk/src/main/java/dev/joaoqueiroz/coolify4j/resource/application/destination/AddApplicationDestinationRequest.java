package dev.joaoqueiroz.coolify4j.resource.application.destination;

/**
 * Existing standalone Docker destination to attach; server compatibility is checked upstream.
 *
 * @param destinationUuid opaque identifier, without whitespace, controls or dot segments
 */
public record AddApplicationDestinationRequest(String destinationUuid) {
    /**
     * Validates the identifier without trimming or interpreting it.
     *
     * @param destinationUuid existing destination identifier
     */
    public AddApplicationDestinationRequest {
        DestinationValidation.identifier(destinationUuid);
    }

    @Override
    public String toString() {
        return "AddApplicationDestinationRequest[content=redacted]";
    }
}
