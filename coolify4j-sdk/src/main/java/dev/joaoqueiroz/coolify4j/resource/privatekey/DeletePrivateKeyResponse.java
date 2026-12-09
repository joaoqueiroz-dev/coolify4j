package dev.joaoqueiroz.coolify4j.resource.privatekey;

/**
 * Immutable server acknowledgement, without a follow-up read or completion guarantee.
 *
 * @param message required server acknowledgement
 */
public record DeletePrivateKeyResponse(String message) {
    /**
     * Validates the acknowledgement.
     *
     * @param message nonblank server value
     */
    public DeletePrivateKeyResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Private key acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "DeletePrivateKeyResponse[content=redacted]";
    }
}
