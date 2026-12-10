package dev.joaoqueiroz.coolify4j.resource.database;

import dev.joaoqueiroz.coolify4j.resource.log.LogLines;

/**
 * Immutable database runtime-log options. Databases do not accept an application service selector.
 *
 * @param lines          required line selection
 * @param showTimestamps request server timestamps
 */
public record DatabaseLogOptions(LogLines lines, boolean showTimestamps) {
    /**
     * Validates the required line selection.
     *
     * @param lines          required selection
     * @param showTimestamps explicit timestamp choice
     */
    public DatabaseLogOptions {
        if (lines == null) {
            throw new IllegalArgumentException("Database log line selection is required.");
        }
    }

    /**
     * {@return 100 trailing lines with timestamps disabled}
     */
    public static DatabaseLogOptions defaults() {
        return new DatabaseLogOptions(LogLines.last(100), false);
    }
}
