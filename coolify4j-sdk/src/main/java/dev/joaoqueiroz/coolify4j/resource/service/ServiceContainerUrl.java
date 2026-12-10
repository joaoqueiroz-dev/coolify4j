package dev.joaoqueiroz.coolify4j.resource.service;

import dev.joaoqueiroz.coolify4j.internal.service.ServiceValidation;

/**
 * Initial URL assignment to a named application container in the new service.
 * Domain syntax, container existence and conflicts are validated by Coolify.
 *
 * @param name Compose application container name
 * @param url  URL or comma-separated URLs, transmitted unchanged
 */
public record ServiceContainerUrl(String name, String url) {
    /**
     * Requires a named container and nonblank URL string.
     *
     * @param name container name
     * @param url  URL string
     */
    public ServiceContainerUrl {
        ServiceValidation.requiredText(name);
        ServiceValidation.requiredText(url);
    }

    @Override
    public String toString() {
        return "ServiceContainerUrl[content=redacted]";
    }
}
