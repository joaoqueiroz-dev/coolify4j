package dev.joaoqueiroz.coolify4j.resource.application.preview;

/**
 * Preview creation/redeployment outcome (HTTP 201 for new previews, 200 for existing previews).
 * A null deployment UUID covers configuration-only and skipped outcomes; inspect the server message.
 * A nonnull UUID identifies a queued deployment and does not guarantee its success.
 *
 * @param message        required server outcome, potentially sensitive
 * @param deploymentUuid optional queued execution identifier
 * @param preview        required preview metadata
 */
public record CreatePreviewResponse(String message, String deploymentUuid, ApplicationPreview preview) {
    /**
     * Requires acknowledgement evidence without substituting a deployment identifier.
     *
     * @param message        nonblank server outcome
     * @param deploymentUuid null when not queued, otherwise nonblank
     * @param preview        metadata with a UUID and positive preview identifier
     */
    public CreatePreviewResponse {
        if (message == null || message.isBlank() || deploymentUuid != null && deploymentUuid.isBlank()
                || preview == null || preview.uuid() == null || preview.uuid().isBlank()
                || preview.pullRequestId() == null || preview.pullRequestId() <= 0) {
            throw new IllegalArgumentException("Preview creation acknowledgement is incomplete.");
        }
    }

    @Override
    public String toString() {
        return "CreatePreviewResponse[content=redacted]";
    }
}
