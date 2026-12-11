package dev.joaoqueiroz.coolify4j.resource.application;

import dev.joaoqueiroz.coolify4j.resource.log.LogLines;

/**
 * Immutable application log options. The selector matches a Compose service label, not a Docker container name.
 * Without a selector, Coolify prefers a running container and may fall back to an existing stopped one.
 *
 * @param lines          required line selection
 * @param showTimestamps request server timestamps
 * @param serviceName    optional exact Compose service name; null leaves selection to Coolify
 */
public record ApplicationLogOptions(LogLines lines, boolean showTimestamps, String serviceName) {
    /**
     * Validates supplied options without normalizing or exposing the selector.
     *
     * @param lines          required line selection
     * @param showTimestamps explicit timestamp choice
     * @param serviceName    optional nonblank selector without controls
     */
    public ApplicationLogOptions {
        if (lines == null) {
            throw new IllegalArgumentException("Application log line selection is required.");
        }
        if (serviceName != null && (serviceName.isBlank()
                || serviceName.codePoints().anyMatch(Character::isISOControl))) {
            throw new IllegalArgumentException("Compose service selector must be nonblank without controls.");
        }
    }

    /**
     * {@return 100 trailing lines, timestamps disabled and no Compose service selector}
     */
    public static ApplicationLogOptions defaults() {
        return new ApplicationLogOptions(LogLines.last(100), false, null);
    }

    @Override
    public String toString() {
        return "ApplicationLogOptions[content=redacted]";
    }
}
