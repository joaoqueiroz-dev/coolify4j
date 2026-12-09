package dev.joaoqueiroz.coolify4j.resource.application.environmentvariable;

/**
 * Immutable application variable; value/realValue may be absent or permanently hidden.
 * Explicit accessors can disclose secrets; text representations redact all content.
 * Missing metadata remains null, not a fabricated false or empty value.
 *
 * @param uuid        opaque variable identifier
 * @param key         variable key
 * @param value       stored value if disclosed
 * @param realValue   resolved value if disclosed
 * @param comment     optional comment
 * @param isPreview   preview selector
 * @param isLiteral   literal flag
 * @param isMultiline multiline flag
 * @param isShownOnce permanent value lock
 * @param isRuntime   runtime inclusion
 * @param isBuildtime build inclusion
 * @param isShared    shared-reference flag
 * @param version     server variable version
 */
public record ApplicationEnvironmentVariable(String uuid, String key, String value,
                                             String realValue, String comment, Boolean isPreview, Boolean isLiteral,
                                             Boolean isMultiline, Boolean isShownOnce, Boolean isRuntime,
                                             Boolean isBuildtime,
                                             Boolean isShared, String version) {
    @Override
    public String toString() {
        return "ApplicationEnvironmentVariable[content=redacted]";
    }
}
