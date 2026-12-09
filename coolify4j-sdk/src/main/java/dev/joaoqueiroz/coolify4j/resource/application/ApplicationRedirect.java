package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Outgoing ApplicationRedirect values; response metadata preserves unknown strings separately.
 */
public enum ApplicationRedirect {
    /**
     * Wire value www.
     */
    WWW("www"),
    /**
     * Wire value non-www.
     */
    NON_WWW("non-www"),
    /**
     * Wire value both.
     */
    BOTH("both");
    private final String wireValue;

    ApplicationRedirect(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * {@return the exact API value}
     */
    public String wireValue() {
        return wireValue;
    }
}
