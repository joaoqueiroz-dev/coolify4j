package dev.joaoqueiroz.coolify4j.resource.privatekey;

/**
 * Immutable server acknowledgement, without a follow-up read or completion guarantee.
 *
 * @param uuid required server acknowledgement
 */
public record UpdatePrivateKeyResponse(String uuid) {
    /**
     * Validates the acknowledgement.
     *
     * @param uuid nonblank server value
     */
    public UpdatePrivateKeyResponse {
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Private key acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "UpdatePrivateKeyResponse[content=redacted]";
    }
}
