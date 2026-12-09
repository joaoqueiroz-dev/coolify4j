package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Outgoing HealthCheckType values; response metadata preserves unknown strings separately.
 */
public enum HealthCheckType {
    /**
     * Wire value http.
     */
    HTTP("http"),
    /**
     * Wire value cmd.
     */
    COMMAND("cmd");
    private final String wireValue;

    HealthCheckType(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * {@return the exact API value}
     */
    public String wireValue() {
        return wireValue;
    }
}
