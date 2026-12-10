package dev.joaoqueiroz.coolify4j.resource.database;

/**
 * Immutable database metadata. Missing/redacted values remain null; databaseType
 * and status preserve unknown values. Numeric IDs, nested servers/settings,
 * passwords, configuration and backup payloads are intentionally not exposed.
 * Connection URL accessors can contain credentials; text output is redacted.
 *
 * @param uuid            opaque database UUID
 * @param name            resource name
 * @param description     optional description
 * @param image           engine image
 * @param databaseType    server type, for example standalone-postgresql
 * @param status          runtime status, not operation completion
 * @param environmentId   numeric environment association
 * @param destinationId   numeric destination association
 * @param destinationType server destination class/type
 * @param isPublic        reported public-network access
 * @param publicPort      reported public port
 * @param serverStatus    reported server functionality, not an SDK probe
 * @param internalDbUrl   nullable sensitive internal connection URL
 * @param externalDbUrl   nullable sensitive external connection URL
 */
public record Database(String uuid, String name, String description, String image, String databaseType,
                       String status, Long environmentId, Long destinationId, String destinationType,
                       Boolean isPublic, Integer publicPort, Boolean serverStatus,
                       String internalDbUrl, String externalDbUrl) {
    @Override
    public String toString() {
        return "Database[content=redacted]";
    }
}
