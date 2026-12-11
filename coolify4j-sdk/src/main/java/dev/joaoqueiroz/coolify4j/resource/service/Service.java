package dev.joaoqueiroz.coolify4j.resource.service;

/**
 * Immutable service stack metadata. Missing fields remain null; unknown type/status strings are preserved.
 * Compose files can contain credentials and are disclosed only when permitted by the server.
 * Nested applications, databases, server details and environment variables are not modeled here.
 * Text representations redact all content; explicit accessors can disclose secrets.
 *
 * @param uuid                          opaque public identifier (the upstream controller hides the numeric service ID)
 * @param name                          service name
 * @param description                   optional description
 * @param serviceType                   one-click type, or null for custom Compose
 * @param status                        aggregate stored container status, not a live health check
 * @param serverStatus                  whether the associated server is functional according to Coolify
 * @param environmentId                 numeric environment identifier
 * @param serverId                      numeric server identifier
 * @param destinationId                 numeric destination identifier
 * @param destinationType               destination morph type
 * @param connectToDockerNetwork        predefined-network connection flag
 * @param isContainerLabelEscapeEnabled label escaping flag
 * @param redactAllEnvValuesInLogs      log redaction flag
 * @param dockerComposeRaw              optional sensitive raw Compose text (not Base64 in responses)
 * @param dockerCompose                 optional sensitive generated Compose text
 * @param createdAt                     unchanged server timestamp
 * @param updatedAt                     unchanged server timestamp
 * @param deletedAt                     unchanged nullable deletion timestamp
 */
public record Service(String uuid, String name, String description, String serviceType, String status,
                      Boolean serverStatus, Long environmentId, Long serverId, Long destinationId,
                      String destinationType, Boolean connectToDockerNetwork, Boolean isContainerLabelEscapeEnabled,
                      Boolean redactAllEnvValuesInLogs, String dockerComposeRaw, String dockerCompose,
                      String createdAt, String updatedAt, String deletedAt) {
    @Override
    public String toString() {
        return "Service[content=redacted]";
    }
}
