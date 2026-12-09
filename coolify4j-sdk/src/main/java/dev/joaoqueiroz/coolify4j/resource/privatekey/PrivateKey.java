package dev.joaoqueiroz.coolify4j.resource.privatekey;

/**
 * Immutable key metadata and optionally disclosed key material. Treat all key
 * material as sensitive; accessors return in-memory strings without secure erasure.
 * Missing or redacted properties remain null. Unknown key types are preserved.
 *
 * @param id           database identifier
 * @param uuid         opaque identifier
 * @param name         display name
 * @param description  description
 * @param privateKey   sensitive private material; absent without sensitive permission
 * @param publicKey    public material
 * @param fingerprint  server fingerprint
 * @param keyType      server-reported key type
 * @param keyBits      server-reported key size
 * @param isWeak       server-reported weakness flag
 * @param isGitRelated Git-related flag
 */
public record PrivateKey(Long id, String uuid, String name, String description,
                         String privateKey, String publicKey, String fingerprint,
                         String keyType, Integer keyBits, Boolean isWeak, Boolean isGitRelated) {
    @Override
    public String toString() {
        return "PrivateKey[content=redacted]";
    }
}
