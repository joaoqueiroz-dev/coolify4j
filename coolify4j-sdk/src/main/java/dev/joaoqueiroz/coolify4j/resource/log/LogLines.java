package dev.joaoqueiroz.coolify4j.resource.log;

import java.util.Objects;

/**
 * Immutable runtime-log tail selection. Complete logs may be large: the transport buffers responses
 * in memory without an SDK size cap.
 */
public final class LogLines {
    private static final LogLines ALL = new LogLines(null);
    private final Integer count;

    private LogLines(Integer count) {
        this.count = count;
    }

    /**
     * Selects a bounded number of trailing lines. Zero is accepted upstream and requests no trailing lines.
     *
     * @param count number of lines from 0 through 10000, inclusive
     * @return immutable selection
     * @throws IllegalArgumentException if count falls outside the supported range
     */
    public static LogLines last(int count) {
        if (count < 0 || count > 10000) {
            throw new IllegalArgumentException("Runtime log line count must be between 0 and 10000.");
        }
        return new LogLines(count);
    }

    /**
     * {@return immutable selection of all logs, encoded using the supported all value}
     */
    public static LogLines all() {
        return ALL;
    }

    /**
     * {@return requested count, or null when all logs were selected}
     */
    public Integer count() {
        return count;
    }

    /**
     * {@return whether all logs were explicitly selected}
     */
    public boolean isAll() {
        return count == null;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LogLines lines && Objects.equals(count, lines.count);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(count);
    }

    @Override
    public String toString() {
        return "LogLines[selection=redacted]";
    }
}
