# Application previews

The SDK exposes five preview operations through `client.applications().previews()`. A preview is scoped by its
application UUID and positive pull request ID, including the manually assigned ID of a Docker Image preview.
The preview's own UUID is response metadata and is not used in the get, domain update, or delete path.

## Verified reference and endpoint inventory

Contract review used official API documentation and upstream commit
[`0cdea003be0c681baa38021f3e5087125c0ef9d9`](https://github.com/coollabsio/coolify/tree/0cdea003be0c681baa38021f3e5087125c0ef9d9),
consulted on 2026-12-08. The paths below are relative to `/api/v1` and use bearer authentication. Token permissions
and the token owner's application access are separate checks; `root` does not bypass team or resource access.

| SDK operation | HTTP endpoint | Success and response | Token ability and controller authorization |
| --- | --- | --- | --- |
| `list(applicationUuid)` | `GET /applications/{uuid}/previews` | 200, array of preview objects | `read`; application `view` |
| `get(applicationUuid, pullRequestId)` | `GET /applications/{uuid}/previews/{pull_request_id}` | 200, preview object | `read`; application `view` |
| `create(applicationUuid, request)` | `POST /applications/{uuid}/previews` | 201 for new previews or 200 for existing previews; `{message, deployment_uuid, preview}` | `deploy`; application `deploy`; creation or changes also require `write` and application `update` |
| `updateDomains(applicationUuid, pullRequestId, request)` | `PATCH /applications/{uuid}/previews/{pull_request_id}` | 200, partial `{uuid, pull_request_id, domains, docker_compose_domains, domain_port_overrides}` | `write`; application `update` |
| `delete(applicationUuid, pullRequestId)` | `DELETE /applications/{uuid}/previews/{pull_request_id}` | 200, `{message}` cleanup request acknowledgement | `delete`; application `delete` |

Official operation pages: [list](https://coolify.io/docs/api/endpoints/applications/list-preview-deployments-by-application-uuid),
[get](https://coolify.io/docs/api/endpoints/applications/get-preview-deployment-by-pull-request-id),
[create/redeploy](https://coolify.io/docs/api/endpoints/applications/create-preview-deployment-by-application-uuid),
[replace domains](https://coolify.io/docs/api/endpoints/applications/update-preview-domains-by-pull-request-id),
and [delete](https://coolify.io/docs/api/endpoints/applications/delete-preview-deployment-by-pull-request-id).
The [permissions guide](https://coolify.io/docs/api/permissions) documents the separate `delete` permission.

Source proofs at the pinned commit:

- [Routes](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/routes/api.php#L330)
  establish methods, paths, and token abilities.
- [Ability middleware](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Middleware/ApiAbility.php)
  applies the route's declared ability or the `root` bypass, without an additional preview DELETE permission check.
- [Preview controller](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/ApplicationPreviewsController.php#L41)
  establishes list/get application ownership checks and response roots. `store` at line 171 establishes mode-specific
  validation, permission checks, persistence before deployment queuing, 200/201 responses, and skipped outcomes.
  `sourceGitType` at line 318 also recognizes Gitea App sources, beyond the creation page's abbreviated description.
- [Domain replacement](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/ApplicationsController.php#L3107)
  establishes the partial 200 response, which the generated documentation leaves empty, and the replacement semantics.
- [Deletion](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/ApplicationsController.php#L6196)
  soft-deletes the preview before invoking cleanup and returning its acknowledgement. Its annotation still mentions
  `write` and `deploy`; the actual route requires `delete`, as documented in the current permissions guide.
- [Cleanup action](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Actions/Application/CleanupPreviewDeployment.php#L24)
  can return early for a nonfunctional server; the controller does not expose this result. A successful DELETE
  therefore cannot prove that remote cleanup completed or was fully queued.
- [Preview model](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Models/ApplicationPreview.php)
  casts the preview ID and domain overrides; the controller's `formatPreview` deliberately returns domain overrides
  even though the model hides that property from generic serialization.
- [Domain port normalization](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Support/DomainPortOverrides.php#L27)
  separates public URLs from internal integer ports. Existing values may contain decimal strings, and empty PHP
  arrays may serialize as `[]`. The SDK converts integer or decimal-string values to `Integer`, accepts `{}` and
  `[]` as empty maps, and preserves null as null. Other shapes or values fail safe decoding.

## Creating, configuring, and redeploying

```java
var previews = client.applications().previews();
var knownPreviews = previews.list(applicationUuid);
var existingPreview = previews.get(applicationUuid, 42);

var configured = previews.create(applicationUuid, CreatePreviewRequest.builder(42)
        .gitType(PreviewGitType.GITHUB)
        .instantDeploy(false)
        .build());

previews.updateDomains(applicationUuid, 42,
        UpdatePreviewDomainsRequest.domains("https://pr42.example.com:3000"));

var outcome = previews.create(applicationUuid, CreatePreviewRequest.builder(42).build());
// Only a nonnull deploymentUuid identifies a newly queued deployment. It is not completion evidence.
```

Import request and provider models from `dev.joaoqueiroz.coolify4j.resource.application.preview`.
Optional creation fields set to null are omitted; they do not clear existing preview metadata. `force` and
`instantDeploy` are also omitted unless supplied, retaining upstream defaults of false and true respectively.
Use `instantDeploy(false)` explicitly when preparing domains before deployment. Requests and response collections
are immutable; builders are mutable and are not thread safe. The client and preview resource can be reused
concurrently. Reusing an existing preview does not imply safe automatic replay of a write.

Git applications accept `GITHUB`, `GITLAB`, `GITEA`, or `BITBUCKET`. An omitted provider is resolved from the
existing preview or a GitHub/GitLab/Gitea App source; other applications need an explicit provider when opening
a preview. An explicitly supplied Bitbucket provider requires a commit of 7 to 40 hexadecimal characters.
The controller's validation rule keys this requirement to the submitted `git_type`; it does not imply that a
commit was recovered for a redeployment whose provider was omitted. Choosing any explicit commit needs `write`.
The server validates the pull request URL and its 2048-character limit. Repository refs, credentials,
eligibility, and deployment policy remain server responsibilities.

Docker Image previews use `.dockerTag("pr_42")`, with no provider or commit. A tag is required when a preview
has no stored tag, including a new preview. An existing image preview can be redeployed with just its ID.
The SDK validates the upstream tag pattern and rejects mixed image/Git choices, but does not read the application
to guess its mode. Dockerfile-only applications without Git are rejected by the server.

`CreatePreviewResponse.deploymentUuid()` is null for both configuration-only and skipped outcomes. The message
retains the server explanation; the SDK does not infer a deployment identifier or invent a completion state.
POST persists preview creation/changes before invoking the deployment queue. A subsequent 429, timeout, or failure
must not be interpreted as proof that no preview was created or changed. The SDK does not retry or read back
automatically. The JDK may perform its own protocol recovery; exactly-once execution is not guaranteed.
The existing `client.deployments().trigger(...)` endpoint remains a separate deployment-level operation.

## Replacing Compose domains and deleting

```java
var web = PreviewComposeDomainRequest.forService("web", "https://pr42.example.com:3000");
var api = PreviewComposeDomainRequest.forService("api", null).withRedirect(null);
var replacement = UpdatePreviewDomainsRequest.composeDomains(List.of(web, api));
var changedDomains = previews.updateDomains(applicationUuid, 42, replacement);

// An authorized explicit deletion request; acknowledgement does not confirm remote cleanup.
var deletion = previews.delete(applicationUuid, 42);
```

Regular domain replacements always send `domains`, including explicit null or empty values to clear domains.
Compose replacements always send `docker_compose_domains` and omit `domains`. The list replaces service domain
configuration: eligible services absent from the list lose their domains. An empty list clears all service domains.
Redirect omission preserves the stored redirect; `.withRedirect(null)` explicitly clears it. A nonnull redirect
uses the existing `ApplicationRedirect` enum. The server determines eligible non-database Compose services.

Domain validation, normalization, duplicate URL detection, DNS cleanup, and cross-resource conflicts belong to
the server. Public response URLs are portless and `domainPortOverrides` contains internal ports. The default
`forceDomainOverride` is false; `.withForceDomainOverride(true)` explicitly opts into accepting conflicts and
their routing consequences. The SDK does not retry a 409 with an override. PATCH returns only domain metadata,
without pretending to return a complete updated preview or requesting an extra GET.

DELETE may cancel deployments and remove preview containers, generated volumes, networks, and records.
Do not issue it against real infrastructure without explicit authorization. Repeating a successful deletion can
return 404; the SDK preserves the error rather than silently reporting success. No idempotency guarantee was
identified for these writes in the reviewed contracts.

## Errors, verification, and limitations

The API can reject resource access, permissions, invalid IDs or fields, unsupported application modes, domain
conflicts (409), or a full deployment queue (429). Documented and controller-observed errors include 400, 401,
403, 404, and 422; instance access policy or runtime failures can produce additional statuses. All unexpected
statuses propagate as `CoolifyApiException` with the status, without exposing remote bodies or headers.
Malformed JSON, wrong roots, invalid known field types, or incomplete write acknowledgements fail with
`CoolifySerializationException`, without parser input or causes that might contain secrets. Transport failures
retain their safe causes. Preview IDs must be 1 through `Integer.MAX_VALUE`; invalid local input sends no request.

Read models preserve absent/redacted values as null, distinguish absent collections from empty collections,
ignore additive fields, and retain unknown provider, runtime status, and redirect strings. Server timestamps
remain strings rather than assuming a timestamp format. Model/request `toString()` methods redact their contents.

`ApplicationPreviewsHttpTest` uses WireMock over local HTTPS with ephemeral certificates and verifies all five
operations, authentication, encoded scope, both POST success statuses, provider and image payloads, skipped and
configuration-only outcomes, null/empty replacements, redirect omission, port-map adaptation, immutable snapshots,
error propagation without retries, strict response decoding, timeouts, and concurrent resource reuse.
These are local contract tests against simulated responses. No real Coolify release or deployed instance was
tested, so documentation/source review is not a claim of runtime compatibility. Preview logs, polling, automatic
deployment completion tracking, and other preview lifecycle endpoints are outside this resource's scope.
