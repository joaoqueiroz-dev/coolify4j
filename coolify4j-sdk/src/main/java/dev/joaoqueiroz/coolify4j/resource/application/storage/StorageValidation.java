package dev.joaoqueiroz.coolify4j.resource.application.storage;

final class StorageValidation {
    private StorageValidation() {
    }

    static void requiredText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Required storage input must be nonblank.");
        }
    }

    static void identifier(String value) {
        requiredText(value);
        if (value.equals(".") || value.equals("..") || value.codePoints().anyMatch(character ->
                Character.isWhitespace(character) || Character.isSpaceChar(character)
                        || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Storage identifier cannot contain whitespace, controls or dot " +
                    "segments.");
        }
    }
}
