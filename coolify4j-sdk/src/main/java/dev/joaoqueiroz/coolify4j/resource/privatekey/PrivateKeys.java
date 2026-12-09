package dev.joaoqueiroz.coolify4j.resource.privatekey;

import java.util.List;

/**
 * Synchronous, thread-safe team private-key operations. Server permissions and
 * team policy apply. Failures use the shared Coolify exception hierarchy.
 * Writes are never automatically retried by the SDK.
 */
public interface PrivateKeys {
    /**
     * Lists keys; read permission is required and private material may be redacted.
     *
     * @return immutable key list
     */
    List<PrivateKey> list();

    /**
     * Looks up one key; missing keys fail with HTTP 404.
     *
     * @param uuid nonblank opaque identifier, without whitespace, controls or dot segments
     * @return key, with nullable redacted properties
     */
    PrivateKey get(String uuid);

    /**
     * Registers an existing private key; requires write and authorized team role.
     *
     * @param request nonnull registration
     * @return created identifier (201)
     */
    CreatePrivateKeyResponse create(CreatePrivateKeyRequest request);

    /**
     * Updates supplied fields; key replacement can refresh remote SSH connections.
     *
     * @param uuid    nonblank opaque identifier
     * @param request nonnull partial update
     * @return updated identifier (201), not proof of remote synchronization
     */
    UpdatePrivateKeyResponse update(String uuid, UpdatePrivateKeyRequest request);

    /**
     * Deletes an unused key; requires delete and authorized team role.
     * The server refuses keys referenced by servers, applications, storage or Git integrations.
     *
     * @param uuid nonblank opaque identifier
     * @return deletion acknowledgement (200)
     */
    DeletePrivateKeyResponse delete(String uuid);
}
