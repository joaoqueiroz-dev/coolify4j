package dev.joaoqueiroz.coolify4j.resource.application.destination;

final class DestinationValidation {
    private DestinationValidation() {
    }

    static void identifier(String value) {
        if (value == null || value.isBlank() || value.equals(".") || value.equals("..")
                || value.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException(
                    "Destination identifier must be nonblank without whitespace, controls or dot segments.");
        }
    }

    static void message(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Destination acknowledgement message is required.");
        }
    }
}
