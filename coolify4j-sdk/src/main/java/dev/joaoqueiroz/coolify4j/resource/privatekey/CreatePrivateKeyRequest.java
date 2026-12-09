package dev.joaoqueiroz.coolify4j.resource.privatekey;

/**
 * Immutable key registration request. Content is transmitted unchanged; Coolify
 * validates cryptography and accepts plain private-key text or base64 on creation.
 *
 * @param privateKey  required sensitive private material
 * @param name        optional name; null omits it and allows a server-generated name
 * @param description optional description; null omits it and allows server defaults
 */
public record CreatePrivateKeyRequest(String privateKey, String name, String description) {
    /**
     * Validates required input without parsing or echoing sensitive material.
     *
     * @param privateKey  nonblank private material
     * @param name        optional nonblank name
     * @param description optional description
     */
    public CreatePrivateKeyRequest {
        if (privateKey == null || privateKey.isBlank()) {
            throw new IllegalArgumentException("Private key material is required.");
        }
        if (name != null && name.isBlank()) {
            throw new IllegalArgumentException("Supplied private key name must be nonblank.");
        }
    }

    @Override
    public String toString() {
        return "CreatePrivateKeyRequest[content=redacted]";
    }
}
