package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Creation acknowledgement or a reported skipped-deployment outcome.
 * A message-only outcome can follow resource creation; it is not a failed-write guarantee.
 *
 * @param uuid    created UUID, absent for a message-only alternate outcome
 * @param domains server-reported URLs
 * @param message alternate outcome, potentially sensitive
 */
public record CreateApplicationResponse(String uuid, String domains, String message) {
    /**
     * Requires meaningful server evidence.
     *
     * @param uuid    optional nonblank identifier
     * @param domains optional URLs
     * @param message optional nonblank alternate outcome
     */
    public CreateApplicationResponse {
        if ((uuid == null || uuid.isBlank()) && (message == null || message.isBlank())) {
            throw new IllegalArgumentException("Application creation acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "CreateApplicationResponse[content=redacted]";
    }
}
