package dev.joaoqueiroz.coolify4j.resource.application.destination;

/**
 * Immutable primary or additional application destination metadata; missing fields remain null.
 *
 * @param uuid       opaque destination identifier
 * @param name       destination name
 * @param network    Docker network name, possibly null
 * @param serverUuid opaque server identifier, possibly null
 * @param serverId   internal server database identifier
 * @param isPrimary  whether this is the primary destination
 */
public record ApplicationDestination(String uuid, String name, String network, String serverUuid,
                                     Long serverId, Boolean isPrimary) {
    @Override
    public String toString() {
        return "ApplicationDestination[content=redacted]";
    }
}
