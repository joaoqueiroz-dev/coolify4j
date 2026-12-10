package dev.joaoqueiroz.coolify4j.resource.service;

import dev.joaoqueiroz.coolify4j.internal.service.ServiceValidation;

/**
 * Service or variable deletion acknowledgement. Queued work may still fail later.
 *
 * @param message required server acknowledgement
 */
public record ServiceOperationResponse(String message) {
    /**
     * Requires an acknowledgement rather than accepting an empty success object.
     *
     * @param message required server message
     */
    public ServiceOperationResponse {
        ServiceValidation.requiredText(message);
    }

    @Override
    public String toString() {
        return "ServiceOperationResponse[content=redacted]";
    }
}
