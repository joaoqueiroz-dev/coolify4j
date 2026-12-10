package dev.joaoqueiroz.coolify4j.resource.service.environmentvariable;

/**
 * Immutable variable metadata. Values require sensitive-read permission and may still be hidden by permanent locks
 * or inaccessible shared references. Missing metadata remains null. Text representations redact all content.
 *
 * @param uuid        variable UUID
 * @param key         variable key
 * @param value       optional sensitive stored value
 * @param realValue   optional sensitive resolved value
 * @param comment     optional comment
 * @param isLiteral   literal flag
 * @param isMultiline multiline flag
 * @param isShownOnce permanent value lock; false cannot unlock an existing lock
 * @param isShared    shared-reference flag
 * @param version     server variable version
 */
public record ServiceEnvironmentVariable(String uuid, String key, String value, String realValue, String comment,
                                         Boolean isLiteral, Boolean isMultiline, Boolean isShownOnce,
                                         Boolean isShared, String version) {
    @Override
    public String toString() {
        return "ServiceEnvironmentVariable[content=redacted]";
    }
}
