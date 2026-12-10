package dev.joaoqueiroz.coolify4j.resource.service;

import java.util.List;

import dev.joaoqueiroz.coolify4j.internal.service.ServiceValidation;

/**
 * Creation acknowledgement, not proof that an instant deployment completed.
 *
 * @param uuid    required created UUID
 * @param domains required immutable container domain strings; entries may contain comma-separated URLs
 */
public record CreateServiceResponse(String uuid, List<String> domains) {
    /**
     * Validates and snapshots the controller's acknowledgement.
     *
     * @param uuid    required UUID
     * @param domains required array (may be empty)
     */
    public CreateServiceResponse {
        ServiceValidation.requiredText(uuid);
        if (domains == null) {
            throw new IllegalArgumentException("Service creation domains are required.");
        }
        domains = List.copyOf(domains);
    }

    @Override
    public String toString() {
        return "CreateServiceResponse[content=redacted]";
    }
}
