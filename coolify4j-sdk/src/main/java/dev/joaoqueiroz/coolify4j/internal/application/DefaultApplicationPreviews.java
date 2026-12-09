package dev.joaoqueiroz.coolify4j.internal.application;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.application.preview.ApplicationPreview;
import dev.joaoqueiroz.coolify4j.resource.application.preview.ApplicationPreviews;
import dev.joaoqueiroz.coolify4j.resource.application.preview.CreatePreviewRequest;
import dev.joaoqueiroz.coolify4j.resource.application.preview.CreatePreviewResponse;
import dev.joaoqueiroz.coolify4j.resource.application.preview.DeletePreviewResponse;
import dev.joaoqueiroz.coolify4j.resource.application.preview.PreviewComposeDomain;
import dev.joaoqueiroz.coolify4j.resource.application.preview.PreviewComposeDomainRequest;
import dev.joaoqueiroz.coolify4j.resource.application.preview.UpdatePreviewDomainsRequest;
import dev.joaoqueiroz.coolify4j.resource.application.preview.UpdatePreviewDomainsResponse;

/**
 * Internal preview implementation sharing transport, authentication, and safe decoding policies.
 */
public final class DefaultApplicationPreviews implements ApplicationPreviews {
    private final ApiTransport transport;

    /**
     * Creates preview operations using the client's shared transport.
     *
     * @param transport shared client transport
     */
    public DefaultApplicationPreviews(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<ApplicationPreview> list(String applicationUuid) {
        validateApplicationUuid(applicationUuid);
        return transport.getList(PreviewWire.class, "applications", applicationUuid, "previews").stream()
                .map(DefaultApplicationPreviews::preview).toList();
    }

    @Override
    public ApplicationPreview get(String applicationUuid, int pullRequestId) {
        validateApplicationUuid(applicationUuid);
        validatePullRequestId(pullRequestId);
        return preview(transport.getObject(PreviewWire.class,
                "applications", applicationUuid, "previews", Integer.toString(pullRequestId)));
    }

    @Override
    public CreatePreviewResponse create(String applicationUuid, CreatePreviewRequest request) {
        validateApplicationUuid(applicationUuid);
        if (request == null) {
            throw new IllegalArgumentException("Preview creation request is required.");
        }
        CreateWire response = transport.postResponse(CreateWire.class, createPayload(request), 201, 200,
                "applications", applicationUuid, "previews").value();
        try {
            return new CreatePreviewResponse(response.message(), response.deploymentUuid(),
                    response.preview() == null ? null : preview(response.preview()));
        } catch (IllegalArgumentException exception) {
            throw new CoolifySerializationException();
        }
    }

    @Override
    public UpdatePreviewDomainsResponse updateDomains(String applicationUuid, int pullRequestId,
                                                      UpdatePreviewDomainsRequest request) {
        validateApplicationUuid(applicationUuid);
        validatePullRequestId(pullRequestId);
        if (request == null) {
            throw new IllegalArgumentException("Preview domain replacement is required.");
        }
        PreviewWire response = transport.patchObject(PreviewWire.class, domainPayload(request), 200,
                "applications", applicationUuid, "previews", Integer.toString(pullRequestId));
        ApplicationPreview metadata = preview(response);
        try {
            return new UpdatePreviewDomainsResponse(metadata.uuid(), metadata.pullRequestId(), metadata.domains(),
                    metadata.dockerComposeDomains(), metadata.domainPortOverrides());
        } catch (IllegalArgumentException exception) {
            throw new CoolifySerializationException();
        }
    }

    @Override
    public DeletePreviewResponse delete(String applicationUuid, int pullRequestId) {
        validateApplicationUuid(applicationUuid);
        validatePullRequestId(pullRequestId);
        return transport.deleteObject(DeletePreviewResponse.class,
                "applications", applicationUuid, "previews", Integer.toString(pullRequestId));
    }

    private static Map<String, Object> createPayload(CreatePreviewRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pull_request_id", request.pullRequestId());
        putIfPresent(body, "pull_request_html_url", request.pullRequestHtmlUrl());
        putIfPresent(body, "git_type", request.gitType() == null ? null : request.gitType().wireValue());
        putIfPresent(body, "commit", request.commit());
        putIfPresent(body, "docker_tag", request.dockerTag());
        putIfPresent(body, "force", request.force());
        putIfPresent(body, "instant_deploy", request.instantDeploy());
        return body;
    }

    private static Map<String, Object> domainPayload(UpdatePreviewDomainsRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (request.dockerComposeDomains() == null) {
            body.put("domains", request.domains());
        } else {
            body.put("docker_compose_domains", request.dockerComposeDomains().stream()
                    .map(DefaultApplicationPreviews::composePayload).toList());
        }
        body.put("force_domain_override", request.forceDomainOverride());
        return body;
    }

    private static Map<String, Object> composePayload(PreviewComposeDomainRequest entry) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", entry.name());
        body.put("domain", entry.domain());
        if (entry.hasRedirect()) {
            body.put("redirect", entry.redirect() == null ? null : entry.redirect().wireValue());
        }
        return body;
    }

    private static void putIfPresent(Map<String, Object> body, String name, Object value) {
        if (value != null) {
            body.put(name, value);
        }
    }

    private static ApplicationPreview preview(PreviewWire response) {
        try {
            return new ApplicationPreview(response.uuid(), response.pullRequestId(), response.pullRequestHtmlUrl(),
                    response.gitType(), response.status(), response.domains(), response.dockerComposeDomains(),
                    domainPorts(response.domainPortOverrides()), response.dockerRegistryImageTag(),
                    response.lastOnlineAt(), response.createdAt(), response.updatedAt());
        } catch (IllegalArgumentException exception) {
            throw new CoolifySerializationException();
        }
    }

    private static Map<String, Integer> domainPorts(Object value) {
        if (value == null) {
            return null;
        }
        // PHP array casts can encode an empty map as []; populated maps use public URL keys.
        if (value instanceof List<?> list && list.isEmpty()) {
            return Map.of();
        }
        if (!(value instanceof Map<?, ?> entries)) {
            throw new CoolifySerializationException();
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : entries.entrySet()) {
            if (!(entry.getKey() instanceof String domain)) {
                throw new CoolifySerializationException();
            }
            if (entry.getValue() instanceof Integer port) {
                result.put(domain, port);
            } else if (entry.getValue() instanceof String port && port.matches("[0-9]+")) {
                try {
                    result.put(domain, Integer.valueOf(port));
                } catch (NumberFormatException exception) {
                    throw new CoolifySerializationException();
                }
            } else {
                throw new CoolifySerializationException();
            }
        }
        return Map.copyOf(result);
    }

    private static void validateApplicationUuid(String applicationUuid) {
        if (applicationUuid == null || applicationUuid.isBlank()
                || applicationUuid.equals(".") || applicationUuid.equals("..")
                || applicationUuid.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Application identifier must be nonblank without whitespace, "
                    + "controls or dot segments.");
        }
    }

    private static void validatePullRequestId(int pullRequestId) {
        if (pullRequestId <= 0) {
            throw new IllegalArgumentException("Preview identifier must be positive.");
        }
    }

    private record CreateWire(String message, String deploymentUuid, PreviewWire preview) {
        @Override
        public String toString() {
            return "CreateWire[content=redacted]";
        }
    }

    private record PreviewWire(String uuid, Integer pullRequestId, String pullRequestHtmlUrl, String gitType,
                               String status, String domains, List<PreviewComposeDomain> dockerComposeDomains,
                               Object domainPortOverrides, String dockerRegistryImageTag,
                               String lastOnlineAt, String createdAt, String updatedAt) {
        @Override
        public String toString() {
            return "PreviewWire[content=redacted]";
        }
    }
}
