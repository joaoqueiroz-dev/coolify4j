package dev.joaoqueiroz.coolify4j.internal.deployment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.deployment.CancelDeploymentResponse;
import dev.joaoqueiroz.coolify4j.resource.deployment.Deployment;
import dev.joaoqueiroz.coolify4j.resource.deployment.DeploymentHistory;
import dev.joaoqueiroz.coolify4j.resource.deployment.DeploymentTriggerResult;
import dev.joaoqueiroz.coolify4j.resource.deployment.Deployments;
import dev.joaoqueiroz.coolify4j.resource.deployment.TriggerDeploymentRequest;
import dev.joaoqueiroz.coolify4j.resource.deployment.TriggerDeploymentResponse;

/**
 * Internal deployment operations; not a supported public SDK contract.
 */
public final class DefaultDeployments implements Deployments {
    private final ApiTransport transport;

    /**
     * Creates resource operations sharing the existing transport.
     *
     * @param transport shared transport
     */
    public DefaultDeployments(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<Deployment> list() {
        return transport.getList(Deployment.class, "deployments");
    }

    @Override
    public Deployment get(String uuid) {
        validateIdentifier(uuid);
        return transport.getObject(Deployment.class, "deployments", uuid);
    }

    @Override
    public DeploymentHistory listForApplication(String applicationUuid) {
        return listForApplication(applicationUuid, 0, 10);
    }

    @Override
    public DeploymentHistory listForApplication(String applicationUuid, int skip, int take) {
        validateIdentifier(applicationUuid);
        if (skip < 0 || take < 1) {
            throw new IllegalArgumentException("History skip must be nonnegative and take must be positive.");
        }
        return transport.getObject(DeploymentHistory.class,
                Map.of("skip", Integer.toString(skip), "take", Integer.toString(take)),
                "deployments", "applications", applicationUuid);
    }

    @Override
    public TriggerDeploymentResponse trigger(String resourceUuid) {
        return trigger(TriggerDeploymentRequest.builder().resourceUuid(resourceUuid).build());
    }

    @Override
    public TriggerDeploymentResponse trigger(TriggerDeploymentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Deployment trigger request is required.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        if (!request.resourceUuids().isEmpty()) {
            body.put("uuid", String.join(",", request.resourceUuids()));
        } else {
            body.put("tag", String.join(",", request.tags()));
        }
        body.put("force", request.force());
        body.put("cancel_previous", request.cancelPrevious().name().toLowerCase(Locale.ROOT));
        if (request.pullRequestId() != null) {
            body.put("pull_request_id", request.pullRequestId());
        }
        if (request.dockerTag() != null) {
            body.put("docker_tag", request.dockerTag());
        }
        TriggerPayload payload = transport.postObject(TriggerPayload.class, body, 200, "deploy");
        List<DeploymentTriggerResult> results = new java.util.ArrayList<>();
        if (payload.deployments() != null) {
            results.addAll(payload.deployments());
        }
        if (payload.details() != null) {
            results.addAll(payload.details());
        }
        return new TriggerDeploymentResponse(results, payload.message() == null ? List.of() : payload.message());
    }

    @Override
    public CancelDeploymentResponse cancel(String uuid) {
        validateIdentifier(uuid);
        return transport.postObject(CancelDeploymentResponse.class, null, 200, "deployments", uuid, "cancel");
    }

    private static void validateIdentifier(String uuid) {
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Deployment/application identifier must be nonblank without " +
                    "whitespace, controls, or dot segments.");
        }
    }

    // UUID and tag selectors produce different envelopes in the inspected controller.
    private record TriggerPayload(List<DeploymentTriggerResult> deployments,
                                  List<DeploymentTriggerResult> details, List<String> message) {
        private TriggerPayload {
            if ((deployments == null && message == null)
                    || (deployments != null && deployments.stream().anyMatch(java.util.Objects::isNull))
                    || (details != null && details.stream().anyMatch(java.util.Objects::isNull))
                    || (message != null && message.stream().anyMatch(java.util.Objects::isNull))) {
                throw new IllegalArgumentException("Deployment trigger envelope is incomplete.");
            }
        }
    }
}
