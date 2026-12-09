package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Update acknowledgement or alternate skipped-deployment outcome.
 *
 * @param uuid    updated identifier, absent for a message-only outcome
 * @param message alternate server outcome, potentially sensitive
 */
public record UpdateApplicationResponse(String uuid, String message) {
    /**
     * Requires meaningful acknowledgement.
     *
     * @param uuid    optional identifier
     * @param message optional alternate outcome
     */
    public UpdateApplicationResponse {
        if ((uuid == null || uuid.isBlank()) && (message == null || message.isBlank())) {
            throw new IllegalArgumentException("Application update acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "UpdateApplicationResponse[content=redacted]";
    }
}
