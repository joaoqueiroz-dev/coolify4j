package dev.joaoqueiroz.coolify4j.internal.database;

import java.math.BigDecimal;
import java.util.List;

/**
 * Internal database input validation; not a supported public SDK contract.
 */
public final class DatabaseValidation {
    private DatabaseValidation() {
    }

    /**
     * Requires text without echoing supplied values.
     *
     * @param value required value
     */
    public static void requiredText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A nonblank database operation value is required.");
        }
    }

    /**
     * Validates one opaque path segment.
     *
     * @param value opaque identifier
     */
    public static void identifier(String value) {
        requiredText(value);
        if (value.equals(".") || value.equals("..") || value.codePoints().anyMatch(character ->
                Character.isWhitespace(character) || Character.isSpaceChar(character)
                        || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Database operation identifier cannot contain whitespace, controls or " +
                    "dot segments.");
        }
    }

    /**
     * Snapshots an optional list, rejecting null elements safely.
     *
     * @param values optional values
     * @return immutable values or null
     */
    public static List<String> snapshot(List<String> values) {
        if (values == null) {
            return null;
        }
        if (values.stream().anyMatch(value -> value == null)) {
            throw new IllegalArgumentException("Database option lists cannot contain null entries.");
        }
        return List.copyOf(values);
    }

    /**
     * Validates an optional integer without exposing input values.
     *
     * @param value   optional number
     * @param minimum inclusive lower bound
     * @param maximum inclusive upper bound
     */
    public static void range(Integer value, int minimum, int maximum) {
        if (value != null && (value < minimum || value > maximum)) {
            throw new IllegalArgumentException("Backup numeric option is outside the supported range.");
        }
    }

    /**
     * Validates an optional decimal storage limit without narrowing its precision.
     *
     * @param value optional limit
     */
    public static void nonnegative(BigDecimal value) {
        if (value != null && value.signum() < 0) {
            throw new IllegalArgumentException("Backup storage limits must be nonnegative.");
        }
    }
}
