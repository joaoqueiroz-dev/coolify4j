package dev.joaoqueiroz.coolify4j.resource.application.tag;

import java.util.List;

/**
 * Synchronous, thread-safe application tag associations sharing the client's transport.
 * Team ownership and resource authorization are enforced by the server. No retries are performed.
 */
public interface ApplicationTags {
    /**
     * Lists tags currently assigned to an application; requires read permission and resource view access.
     *
     * @param applicationUuid nonblank opaque identifier without whitespace, controls or dot segments
     * @return immutable snapshot of assigned tags, possibly empty
     */
    List<ApplicationTag> list(String applicationUuid);

    /**
     * Creates or reuses a team tag by name and assigns it; requires write and resource update access.
     * The server sanitizes, trims and lowercases the name, then requires at least two characters.
     *
     * @param applicationUuid application identifier
     * @param tagName         name sent unchanged; nonblank with at least two Unicode code points and no controls
     * @return immutable snapshot of all tags assigned after the operation, including existing assignments
     */
    List<ApplicationTag> assign(String applicationUuid, String tagName);

    /**
     * Creates or reuses and assigns several names in one request. Existing assignments are preserved.
     * Names are sent unchanged; sanitization, case conversion and deduplication belong to the server.
     * Requires write permission and resource update access. The batch has no asserted atomicity guarantee.
     *
     * @param applicationUuid application identifier
     * @param tagNames        nonempty list of names satisfying {@link #assign(String, String)}
     * @return immutable snapshot of all assigned tags, without assuming correspondence to request order
     */
    List<ApplicationTag> assignAll(String applicationUuid, List<String> tagNames);

    /**
     * Removes an association by tag UUID; requires delete permission and resource update access.
     * At the inspected upstream revision this retains the team tag even when it becomes unassigned.
     * A missing application, tag or association raises HTTP 404. No follow-up read is performed.
     *
     * @param applicationUuid application identifier
     * @param tagUuid         tag identifier with the same restrictions as applicationUuid
     * @return server acknowledgement of association removal
     */
    RemoveApplicationTagResponse remove(String applicationUuid, String tagUuid);
}
