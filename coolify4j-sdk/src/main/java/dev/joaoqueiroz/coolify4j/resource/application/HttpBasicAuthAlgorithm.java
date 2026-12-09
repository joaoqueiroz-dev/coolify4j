package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Outgoing HttpBasicAuthAlgorithm values; response metadata preserves unknown strings separately.
 */
public enum HttpBasicAuthAlgorithm {
    /**
     * Wire value bcrypt.
     */
    BCRYPT("bcrypt"),
    /**
     * Wire value argon2id.
     */
    ARGON2ID("argon2id");
    private final String wireValue;

    HttpBasicAuthAlgorithm(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * {@return the exact API value}
     */
    public String wireValue() {
        return wireValue;
    }
}
