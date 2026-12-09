package dev.joaoqueiroz.coolify4j.resource.application.preview;

/**
 * Cleanup request acknowledgement. It does not prove that remote containers or volumes were removed.
 *
 * @param message required server acknowledgement, potentially sensitive
 */
public record DeletePreviewResponse(String message) {
    /**
     * Validates the server's cleanup acknowledgement.
     *
     * @param message nonblank acknowledgement
     */
    public DeletePreviewResponse {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Preview deletion acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "DeletePreviewResponse[content=redacted]";
    }
}
