package dev.joaoqueiroz.coolify4j.internal.service;

/**
 * Internal validation helpers, outside the supported public API.
 */
public final class ServiceValidation {
    private ServiceValidation() {
    }

    /**
     * Validates an opaque identifier without exposing its contents.
     *
     * @param value identifier
     */
    public static void identifier(String value) {
        if (value == null || value.isBlank() || value.equals(".") || value.equals("..")
                || value.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Service/variable identifier must be nonblank without whitespace, "
                    + "controls or dot segments.");
        }
    }

    /**
     * Validates required text without normalization.
     *
     * @param value required text
     */
    public static void requiredText(String value) {
        if (value == null || value.isBlank() || value.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Required text must be nonblank without controls.");
        }
    }
}
