package dev.joaoqueiroz.coolify4j.internal.application;

import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.application.destination.AddApplicationDestinationRequest;
import dev.joaoqueiroz.coolify4j.resource.application.destination.AddApplicationDestinationResponse;
import dev.joaoqueiroz.coolify4j.resource.application.destination.ApplicationDestination;
import dev.joaoqueiroz.coolify4j.resource.application.destination.ApplicationDestinations;
import dev.joaoqueiroz.coolify4j.resource.application.destination.RemoveApplicationDestinationResponse;

/**
 * Internal application destination associations using shared transport and serialization.
 */
public final class DefaultApplicationDestinations implements ApplicationDestinations {
    private final ApiTransport transport;

    /**
     * Shares the immutable client transport.
     *
     * @param transport shared transport
     */
    public DefaultApplicationDestinations(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<ApplicationDestination> list(String applicationUuid) {
        validateIdentifier(applicationUuid);
        return transport.getList(ApplicationDestination.class, "applications", applicationUuid, "destinations");
    }

    @Override
    public AddApplicationDestinationResponse add(String applicationUuid, AddApplicationDestinationRequest request) {
        validateIdentifier(applicationUuid);
        if (request == null) {
            throw new IllegalArgumentException("Destination request is required.");
        }
        return transport.postObject(AddApplicationDestinationResponse.class,
                Map.of("destination_uuid", request.destinationUuid()), "applications", applicationUuid, "destinations");
    }

    @Override
    public RemoveApplicationDestinationResponse remove(String applicationUuid, String destinationUuid) {
        validateIdentifier(applicationUuid);
        validateIdentifier(destinationUuid);
        return transport.deleteObject(RemoveApplicationDestinationResponse.class,
                "applications", applicationUuid, "destinations", destinationUuid);
    }

    private static void validateIdentifier(String value) {
        if (value == null || value.isBlank() || value.equals(".") || value.equals("..")
                || value.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException(
                    "Resource identifier must be nonblank without whitespace, controls or dot segments.");
        }
    }
}
