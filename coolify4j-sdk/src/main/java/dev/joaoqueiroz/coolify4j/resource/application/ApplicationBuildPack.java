package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Outgoing ApplicationBuildPack values; response metadata preserves unknown strings separately.
 */
public enum ApplicationBuildPack {
    /**
     * Wire value nixpacks.
     */
    NIXPACKS("nixpacks"),
    /**
     * Wire value railpack.
     */
    RAILPACK("railpack"),
    /**
     * Wire value static.
     */
    STATIC("static"),
    /**
     * Wire value dockerfile.
     */
    DOCKERFILE("dockerfile"),
    /**
     * Wire value dockercompose.
     */
    DOCKERCOMPOSE("dockercompose");
    private final String wireValue;

    ApplicationBuildPack(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * {@return the exact API value}
     */
    public String wireValue() {
        return wireValue;
    }
}
