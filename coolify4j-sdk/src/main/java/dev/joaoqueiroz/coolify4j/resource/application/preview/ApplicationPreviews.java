package dev.joaoqueiroz.coolify4j.resource.application.preview;

import java.util.List;

/**
 * Synchronous application preview operations. Implementations are reusable across threads.
 * All identifiers are scoped to the supplied application; pull request IDs are positive Java integers.
 * Writes have no SDK retries or completion polling.
 */
public interface ApplicationPreviews {
    /**
     * Lists previews in server order, requiring read permission and application visibility.
     *
     * @param applicationUuid application identifier
     * @return immutable list; absent response properties remain null
     */
    List<ApplicationPreview> list(String applicationUuid);

    /**
     * Gets a preview, requiring read permission and application visibility.
     *
     * @param applicationUuid application identifier
     * @param pullRequestId   positive preview identifier, not its UUID
     * @return preview metadata
     */
    ApplicationPreview get(String applicationUuid, int pullRequestId);

    /**
     * Creates or redeploys a preview. Requires deploy; opening or changing a preview also requires write.
     * A null deployment UUID means no deployment was queued, including configuration-only and skipped outcomes.
     *
     * @param applicationUuid application identifier
     * @param request         nonnull preview choices; provider and image requirements also depend on server state
     * @return server outcome, not deployment completion
     */
    CreatePreviewResponse create(String applicationUuid, CreatePreviewRequest request);

    /**
     * Replaces preview domains, requiring write permission and application update authorization.
     * Omitted Compose services lose their domains. The server validates services and domain conflicts.
     *
     * @param applicationUuid application identifier
     * @param pullRequestId   positive preview identifier
     * @param request         nonnull regular or Compose domain replacement
     * @return partial domain acknowledgement, not a complete preview
     */
    UpdatePreviewDomainsResponse updateDomains(String applicationUuid, int pullRequestId,
                                               UpdatePreviewDomainsRequest request);

    /**
     * Requests permanent preview cleanup, requiring delete (or root) permission and application delete authorization.
     * Cancels active deployments and removes preview containers, generated networks and volumes.
     *
     * @param applicationUuid application identifier
     * @param pullRequestId   positive preview identifier
     * @return queued acknowledgement, not cleanup completion
     */
    DeletePreviewResponse delete(String applicationUuid, int pullRequestId);
}
