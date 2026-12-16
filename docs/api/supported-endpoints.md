# Supported endpoints and compatibility

Shared HTTP failures and development alpha.4's structured message/field-error accessors are documented in
[HTTP error diagnostics](errors.md). References below to excluded error bodies mean raw response bodies and generic
exception output; selected JSON diagnostics are available only through explicit, potentially sensitive accessors.

## Reference

Inspected on 2026-12-07 at upstream commit [d79e91c97e90f9dbf2de907a9a2708fbdba9544b](https://github.com/coollabsio/coolify/tree/d79e91c97e90f9dbf2de907a9a2708fbdba9544b). This is a source reference, not a tested Coolify release.

- [OpenAPI JSON](https://github.com/coollabsio/coolify/blob/d79e91c97e90f9dbf2de907a9a2708fbdba9544b/openapi.json)
- [Routes and permission middleware](https://github.com/coollabsio/coolify/blob/d79e91c97e90f9dbf2de907a9a2708fbdba9544b/routes/api.php)
- [Project controller](https://github.com/coollabsio/coolify/blob/d79e91c97e90f9dbf2de907a9a2708fbdba9544b/app/Http/Controllers/Api/ProjectController.php)
- [Endpoint documentation](https://coolify.io/docs/api/endpoints/projects/list-projects)
- [Authorization](https://coolify.io/docs/api/authorization) and [permissions](https://coolify.io/docs/api/permissions)

## Implemented inventory

| SDK operation | Method and path | Permission | Request | Success |
|---|---|---|---|---|
| `client.projects().list()` | `GET /api/v1/projects` | `read` | Complete Bearer token; Accept application/json; no parameters or body | HTTP 200 with JSON array of projects |
| `client.projects().get(uuid)` | `GET /api/v1/projects/{uuid}` | `read` | Complete Bearer token; required opaque path identifier; Accept application/json; no body | HTTP 200 with JSON project object |
| `client.projects().create(request)` | `POST /api/v1/projects` | `write` | JSON name and optional description | HTTP 201 with uuid |
| `client.projects().update(uuid, request)` | `PATCH /api/v1/projects/{uuid}` | `write` | JSON containing only supplied name/description fields | HTTP 201 with uuid, name, description |
| `client.projects().delete(uuid)` | `DELETE /api/v1/projects/{uuid}` | `delete` | Required opaque identifier; no body | HTTP 200 with message |

Project fields: `id` (integer, represented as Long), `uuid`, `name`, `description` (strings). The controller selects these four fields and scopes by token team; shared middleware applies access restrictions. No pagination is documented for this operation.

The schema does not declare required properties or fully describe nullable values. SDK fields therefore allow missing/null values. Unknown fields are ignored; incompatible known-field types, non-object array elements, a null/non-array root, and trailing JSON content are rejected.

The endpoint OpenAPI explicitly documents 400 and 401 failures. Shared middleware can also return authorization and rate-limit failures. The SDK preserves any unexpected HTTP status, including redirects and 5xx, in `CoolifyApiException`; it does not infer causes from human-readable messages. A 404 may indicate an unavailable route rather than a missing project.

The [lookup documentation](https://coolify.io/docs/api/endpoints/projects/get-project-by-uuid), OpenAPI, and controller were checked on the same date and revision. Lookup explicitly documents 400, 401, and 404; the controller returns 404 when no project matches the token team and identifier, authorizes view access, and loads environments. The SDK exposes only the four existing metadata fields; nested environments are ignored until a separate model contract is approved. Both operations require read permission in the routes. Object decoding rejects arrays, scalars, null roots, malformed JSON, incompatible known-field types, and trailing content. No additional required response fields are inferred from the incomplete schema.

The lookup identifier is validated before HTTP execution and encoded as one path segment. Empty/blank values, whitespace, controls, and dot segments are rejected without echoing the supplied value. No RFC 4122 UUID shape is required. A 404 remains an explicit HTTP error, never null or an empty model.

The read operations are synchronous without a deployment or polling phase. No stronger idempotency or consistency guarantee is asserted. The SDK adds no retries.

## Write contract reference

Create, update, and delete were inspected on 2026-12-07 at commit [41fe331f8cfd26540eb6aaa0d3128458974380c1](https://github.com/coollabsio/coolify/tree/41fe331f8cfd26540eb6aaa0d3128458974380c1). This is separate from the earlier read-operation reference above.

- [OpenAPI](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/openapi.json), [routes](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/routes/api.php), and [controller](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Http/Controllers/Api/ProjectController.php).
- [Validation rules](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Support/ValidationPatterns.php), [project lifecycle](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Models/Project.php), and [name/description normalization](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Traits/HasSafeStringAttribute.php).
- Documentation: [create](https://coolify.io/docs/api/endpoints/projects/create-project), [update](https://coolify.io/docs/api/endpoints/projects/update-project-by-uuid), and [delete](https://coolify.io/docs/api/endpoints/projects/delete-project-by-uuid).

The OpenAPI does not mark creation name as required, but the controller requires it, with a 3–255-character name and a character pattern. Description is nullable, limited to 255 characters, and also has a character pattern. The SDK checks only the required nonblank creation name and delegates changing validation rules to the server.

Update uses nullable optional fields and applies only supplied keys. The immutable update builder tracks presence separately from value, permitting explicit JSON null. Description null is preserved by the model setter; the name setter sanitizes strings, so null name must not be interpreted as a guarantee of a stored null. An empty update is rejected locally as a no-op policy. Empty strings are sent unchanged by the SDK; server middleware and validation decide normalization and acceptance.

Creation returns uuid only; update returns uuid/name/description; delete returns message. Separate response records avoid inventing Project.id or making a follow-up GET that would require read permission. A nonblank uuid is required in create/update acknowledgements and a nonblank message in delete acknowledgements, based on the controller's actual success bodies. Missing acknowledgements fail as serialization errors, not fabricated success.

All three operations document 400, 401, 404, and 422 errors; middleware can also produce 403 and 429. Unexpected success statuses are rejected too: PATCH specifically expects 201, while DELETE expects 200. Error bodies are not retained. No idempotency keys, automatic retries, or polling are implemented or asserted.

Project creation triggers default settings and a production environment. Deletion checks server-side emptiness (applications, services, and supported databases); nonempty projects return 400. Deleting an empty project cascades through environments, project settings, and shared project variables. The SDK neither performs a preflight emptiness check nor orchestrates resource deletion. Transport/decoding failure after a write leaves its remote outcome potentially uncertain.

## Environment contract reference

The five environment operations were inspected on 2026-12-07 at commit [41fe331f8cfd26540eb6aaa0d3128458974380c1](https://github.com/coollabsio/coolify/tree/41fe331f8cfd26540eb6aaa0d3128458974380c1). References: [controller](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Http/Controllers/Api/ProjectController.php), [model](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Models/Environment.php), [OpenAPI](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/openapi.json), and the routes/validation references above.

| SDK operation | Method and path | Permission | Success |
|---|---|---|---|
| `environments().list(project)` | `GET /projects/{uuid}/environments` | read | 200 array |
| `environments().get(project, nameOrUuid)` | `GET /projects/{uuid}/{environment_name_or_uuid}` | read | 200 object |
| `environments().create(project, request)` | `POST /projects/{uuid}/environments` | write | 201 uuid |
| `environments().update(project, nameOrUuid, request)` | `PATCH /projects/{uuid}/environments/{environment_name_or_uuid}` | write | 200 uuid/name/description |
| `environments().delete(project, nameOrUuid)` | `DELETE /projects/{uuid}/environments/{environment_name_or_uuid}` | delete | 200 message |

All paths are relative to `/api/v1`. Every operation uses a complete Bearer token and Accept application/json; POST and PATCH use JSON bodies and Content-Type application/json. Lookup deliberately lacks the `environments` segment found in the write paths.

Documentation: [list](https://coolify.io/docs/api/endpoints/projects/get-environments), [lookup](https://coolify.io/docs/api/endpoints/projects/get-environment-by-name-or-uuid), [create](https://coolify.io/docs/api/endpoints/projects/create-environment), [update](https://coolify.io/docs/api/endpoints/projects/update-environment), [delete](https://coolify.io/docs/api/endpoints/projects/delete-environment).

The Environment OpenAPI schema omits uuid, but the list controller selects id/name/uuid, and lookup returns the model including uuid. The SDK exposes those verified metadata fields plus optional description; it ignores project_id, dates with unspecified formats, and nested resources. List descriptions are absent rather than fabricated. Response fields may be missing/null; known-field type mismatches fail. Mutation acknowledgements require nonblank uuid/message, matching the inspected success bodies.

Create accepts only name (required by the controller despite OpenAPI omitting required properties). Its validation uses nameRules; SDK requires a nonblank name and delegates server-specific length, character, and normalization rules. Update accepts name/description with presence separate from null and rejects no-field requests locally. The model normalizes names to lowercase, trims them, and replaces slashes with hyphens; the SDK sends values unchanged and makes no promise that null name remains null remotely. Description null is preserved by the model setter.

For lookup/update/delete, the server searches the exact name first, then UUID, within the selected project. Nonblank names with spaces are supported through percent-encoding; dot segments and controls are rejected. The literal lookup name `environments` overlaps the list route; use UUID to avoid the collision. Project identifiers keep their existing stricter whitespace validation.

Read errors include 400/401/404/422; create and update additionally document 409 for duplicate names. Middleware also enforces token access/permissions (403) and rate limits (429). All unexpected statuses are preserved as HTTP errors. PATCH expects 200 for environments while project PATCH still expects 201.

Delete returns 400 if the environment contains resources. An empty environment's deletion also removes shared environment variables via its model hook. The SDK neither performs a preflight query nor orchestrates resource deletion. These are synchronous controller operations, with no SDK polling or retry loop and no asserted idempotency guarantees. Remote mutation may have occurred before a timeout or decoding failure.

## Server contract reference

Core server operations were inspected on 2026-12-07 at commit [41fe331f8cfd26540eb6aaa0d3128458974380c1](https://github.com/coollabsio/coolify/tree/41fe331f8cfd26540eb6aaa0d3128458974380c1). Primary references: [controller](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Http/Controllers/Api/ServersController.php), [OpenAPI](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/openapi.json), [routes](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/routes/api.php), and [IP/hostname validation](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Rules/ValidServerIp.php).

| SDK operation | Method/path relative to /api/v1 | Permission | Success |
|---|---|---|---|
| `servers().list()` | GET /servers | read | 200 array |
| `servers().get(uuid)` | GET /servers/{uuid} | read | 200 object |
| `servers().create(request)` | POST /servers | write | 201 uuid |
| `servers().update(uuid, request)` | PATCH /servers/{uuid} | write; deploy for proxy changes | 201 uuid |
| `servers().delete(uuid, options)` | DELETE /servers/{uuid} | delete; deploy for force/provider deletion | 200 message |

Official docs: [list](https://coolify.io/docs/api/endpoints/servers/list-servers), [get](https://coolify.io/docs/api/endpoints/servers/get-server-by-uuid), [create](https://coolify.io/docs/api/endpoints/servers/create-server), [update](https://coolify.io/docs/api/endpoints/servers/update-server-by-uuid), and [delete](https://coolify.io/docs/api/endpoints/servers/delete-server-by-uuid).

All operations send Bearer authentication and Accept application/json; POST/PATCH send JSON, DELETE sends no body and four explicit query flags. Servers are team-level endpoints and reject tokens limited to selected project/resource scope. Role, permission, team membership, instance/API access, and IP restrictions remain server-side.

### Response scope and discrepancies

Read metadata exposes id (Long), uuid, name, description, ip, port (Integer), and user. Missing/null/redacted values remain null; nested settings/resources/logs/credentials and future fields are ignored. This deliberately avoids exposing sensitive settings as a generic map. The undocumented get query `resources` is not sent or supported.

OpenAPI describes a full Server for PATCH success, but the inspected controller returns only uuid with 201. UpdateServerResponse follows the controller, avoiding a fabricated full server or extra GET. CreateServerResponse also contains uuid; DeleteServerResponse contains message. A nonblank acknowledgement is required. No release compatibility is inferred from source review or mocks.

### Request coverage

Create supports modern fields name, description, ip, port, user, private_key_uuid, server_role, instant_validate, proxy_type, and ssh_host_key. IP (IPv4, IPv6, or RFC-style hostname) and private key UUID are required by the controller despite the OpenAPI's incomplete required-property declarations. SDK checks those as nonblank, rejects port outside 1–65535 and server-name controls, and delegates detailed validation/normalization to the server. Omitted values leave server defaults intact: generated name, root user, SSH port 22, role both, instant validation false, and upstream proxy defaults. Without a supplied SSH host key the server uses trust on first use; SDK does not retrieve keys or SSH-connect itself.

Update supports the modern shared fields except ssh_host_key, plus concurrent_builds, dynamic_timeout, deployment_queue_limit, server_disk_usage_notification_threshold, server_disk_usage_check_frequency, server_disk_usage_notification_interval_hours, connection_timeout, is_terminal_enabled, wildcard_domain, public_ipv4, public_ipv6, server_timezone, and backup_compression_cpu_percentage. is_terminal_enabled is verified in the controller although absent from OpenAPI. Deprecated is_build_server is intentionally replaced by explicit ServerRole. Roles are deployment/build/both; proxy types are traefik/caddy/none. Response role fields are not restricted by request enums because nested settings are outside the metadata contract.

Partial-update presence is tracked independently of nullable values. All explicitly supplied keys are sent; the server may reject or ignore null for some keys. In this revision wildcard_domain and public IPs support clearing (public IP changes are ignored for localhost); advanced settings filter nulls, private_key_uuid changes only when filled, and server-role/proxy/instant-validation logic is conditional. Therefore explicit JSON null does not universally mean remote clearing. Empty updates are rejected locally. Builders do not replicate server regex, cron, role-transition, provider, subscription, timezone, or configuration validators.

### Deletion and asynchronous effects

SDK defaults: force=false, delete_from_provider=false, remove_ssh_key=false, remove_resources_from_server=false. The final flag intentionally overrides upstream's true default; all four flags are sent so caller choices are unambiguous. Options do not bypass server restrictions. Nonempty primary resources require force; the Coolify host cannot be deleted; provider deletion requires a supported linked provider and team provider credentials; SSH key removal requires no defined resources and can abort deletion if it fails. Transferred servers use an archive-only path and reject provider/key-removal choices.

Force/provider deletion additionally checks deploy permission in the controller and route-level delete permission still applies. Some OpenAPI descriptions mention write instead of delete; the SDK does not infer authorization from those descriptions. Key removal is skipped when provider deletion is selected. Additional-destination applications are detached rather than deleting the entire application; physical removal behavior follows remove_resources_from_server.

Create with instant_validate queues validation. Update may queue validation or proxy changes. Delete can remove records and dispatch cleanup/provider work; 200 acknowledges the request, not remote completion. Default options do not imply a dry run or guarantee zero remote effects. HTTP/decoding failure after any write can leave an uncertain result. No SDK retry loop, preflight cleanup, job polling, or idempotency guarantee is added.

Documented failures include 400/401/404/422 and operation-specific 403; middleware/upstream services can also produce 429 and 5xx. All unexpected statuses are preserved. The approved scope is core registration/metadata/update/deletion, not all /servers subresources: cloud provisioning, validation/reset-host-key endpoints, resources/domains, proxy maintenance, registries, migration, monitoring, destinations, and shared variables remain separate work.

## Deployment contract reference

Inspected on 2026-12-07 at commit [41fe331f8cfd26540eb6aaa0d3128458974380c1](https://github.com/coollabsio/coolify/tree/41fe331f8cfd26540eb6aaa0d3128458974380c1): [DeployController](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Http/Controllers/Api/DeployController.php), [routes](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/routes/api.php), [Application](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Models/Application.php), and [OpenAPI](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/openapi.json).

| SDK operation | Method/path relative to /api/v1 | Permission | Success |
|---|---|---|---|
| `deployments().list()` | GET /deployments | read | 200 array of active executions |
| `deployments().get(uuid)` | GET /deployments/{uuid} | read | 200 metadata |
| `deployments().listForApplication(uuid, skip, take)` | GET /deployments/applications/{uuid} | read | 200 count/deployments |
| `deployments().trigger(request)` | POST /deploy | deploy; write for some preview changes | 200 outcomes/messages |
| `deployments().cancel(uuid)` | POST /deployments/{uuid}/cancel | deploy | 200 message/deployment_uuid/status |

Official docs: [active list](https://coolify.io/docs/api/endpoints/deployments/list-deployments), [lookup](https://coolify.io/docs/api/endpoints/deployments/get-deployment-by-uuid), [application history](https://coolify.io/docs/api/endpoints/deployments/list-deployments-by-app-uuid), [trigger](https://coolify.io/docs/api/endpoints/deployments/deploy-by-tag-or-uuid), and [cancel](https://coolify.io/docs/api/endpoints/deployments/cancel-deployment-by-uuid).

Bearer authentication and Accept application/json apply throughout. Trigger uses a JSON body supported by the controller's input handling although OpenAPI omits requestBody. Cancel sends no body. GET /deploy is deliberately unused because mutation requires POST. Resource/team access restrictions remain server-side.

The active list includes queued/in_progress only. History uses skip>=0 and take>=1 (defaults 0/10), with count representing the total before pagination and newest entries first. No undocumented upper bound is imposed. Metadata exposes id (Long), deployment_uuid, status, commit, server_id (Long), and application_id (String). Missing metadata remains null; unknown statuses are preserved. The original metadata-only model ignored logs and timestamps. The approved observability extension now exposes raw logs and nullable timestamp strings; see [deployment observability](deployment-observability.md) for its newer source reference and compatibility policy. Configuration snapshots remain ignored.

Trigger requires exactly one comma-separated uuid or tag selection. The SDK accepts immutable selector lists and rejects embedded commas. It sends force=false and cancel_previous=none by default; supported cancellation policies are none/queued/building. Positive pull_request_id applies only to UUID previews; docker_tag requires that preview and applies upstream only to Docker-image applications. Preview creation/changes can additionally require write. No client-side Docker syntax or complete server-validation replica is provided.

The actual UUID response has a deployments array with optional message/resource_uuid/deployment_uuid. A meaningful item need not contain an execution UUID; unknown selections may be omitted and deduplication may return an existing execution. Tag responses instead have message as an array and optional details with resource/execution UUIDs. The SDK normalizes details into deployments and retains global tag messages separately, without guessing their association. Missing required envelopes or malformed known fields produce safe serialization errors.

Trigger HTTP 200 is not aggregate success or completion. Batches are not transactional; queue-full 429 can occur after earlier resources were queued. Cancellation accepts queued/in_progress executions, records cancellation and attempts cleanup/GitHub synchronization, but caught side-effect failures mean acknowledgement is not proof of complete remote termination. Terminal/conflicting statuses can produce 400. Errors include 400/401/403/404/422/429/5xx; all unexpected statuses remain HTTP errors. No automatic retry, polling, idempotency guarantee, or real deployment operation is included in validation.

## Private-key contract reference

Inspected on 2026-12-08 at [41fe331f8cfd26540eb6aaa0d3128458974380c1](https://github.com/coollabsio/coolify/tree/41fe331f8cfd26540eb6aaa0d3128458974380c1): [SecurityController](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Http/Controllers/Api/SecurityController.php), [PrivateKey model](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Models/PrivateKey.php), [policy](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Policies/PrivateKeyPolicy.php), [routes](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/routes/api.php), and [OpenAPI](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/openapi.json).

| SDK operation | Method/path relative to /api/v1 | Permission | Success |
|---|---|---|---|
| `privateKeys().list()` | GET /security/keys | read | 200 array |
| `privateKeys().get(uuid)` | GET /security/keys/{uuid} | read | 200 object |
| `privateKeys().create(request)` | POST /security/keys | write | 201 uuid |
| `privateKeys().update(uuid, request)` | PATCH /security/keys/{uuid} | write | 201 uuid |
| `privateKeys().delete(uuid)` | DELETE /security/keys/{uuid} | delete | 200 message |

Official docs: [list](https://coolify.io/docs/api/endpoints/private-keys/list-private-keys), [get](https://coolify.io/docs/api/endpoints/private-keys/get-private-key-by-uuid), [create](https://coolify.io/docs/api/endpoints/private-keys/create-private-key), [update](https://coolify.io/docs/api/endpoints/private-keys/update-private-key), [delete](https://coolify.io/docs/api/endpoints/private-keys/delete-private-key-by-uuid).

All operations use Bearer authentication and Accept application/json. POST/PATCH send JSON; DELETE is bodyless. Keys are team-scoped; limited tokens can be rejected by shared access middleware. Creation requires admin/owner policy; update/delete enforce team admin/owner policy, with special system-resource restrictions. Private material is hidden unless sensitive access is authorized. Permissions alone do not bypass role/team policy.

List has no documented pagination. Read fields are id (Long), uuid, name, description, private_key, public_key, fingerprint, key_type (String), key_bits (Integer), is_weak and is_git_related (Boolean). Missing/redacted values remain null; future key types are preserved. Dates, team_id and additional fields are ignored. Explicit key accessors are sensitive; all object text representations are redacted. No secure memory erasure is promised.

Create requires private_key and optionally name/description. Null optional inputs are omitted; upstream generates a name and defaults an unfilled description. The SDK rejects blank material or a supplied blank name, but does not parse, trim, decode, or generate keys. Creation checks duplicate fingerprints and attempts base64 decoding for non-PEM input. Update accepts only name/description/private_key and does not perform that controller-level base64 conversion. The model validates new/changed material, supported unencrypted formats, algorithms and minimum sizes; unchanged legacy material can still be renamed. Upstream rules remain authoritative.

Update presence is separate from value. Description null is sent explicitly; supplied name/material must be nonblank. No-field requests fail locally. POST/PATCH acknowledgements require nonblank uuid, DELETE requires nonblank message. No follow-up GET or fabricated full model is used.

Changed material can trigger filesystem storage and SSH connection refresh; synchronization exceptions may be caught after persistence. A 201 is not proof of completed remote synchronization. Deletion refuses in-use keys (422), checking servers, applications, S3 storage and Git integrations. Otherwise it force-deletes the record and removes the stored key file; the SDK does not detach users or edit remote authorized_keys. Failures include 400/401/403/404/422/429/5xx, with all unexpected statuses preserved and bodies excluded from diagnostics. Timeout/decoding failure after a write leaves an uncertain outcome. No SDK retry, polling, or documented idempotency guarantee is assumed.

## Application contract reference

Inspected on 2026-12-08 at [41fe331f8cfd26540eb6aaa0d3128458974380c1](https://github.com/coollabsio/coolify/tree/41fe331f8cfd26540eb6aaa0d3128458974380c1): [ApplicationsController](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/app/Http/Controllers/Api/ApplicationsController.php), [shared validation](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/bootstrap/helpers/api.php), [deployment queue helper](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/bootstrap/helpers/applications.php), [routes](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/routes/api.php), and [OpenAPI](https://github.com/coollabsio/coolify/blob/41fe331f8cfd26540eb6aaa0d3128458974380c1/openapi.json).

| SDK operation | Method/path relative to /api/v1 | Permission | Success |
|---|---|---|---|
| `applications().list()` / `listByTag(tag)` | GET /applications; optional tag query | read | 200 array |
| `applications().get(uuid)` | GET /applications/{uuid} | read | 200 metadata |
| `create(PUBLIC_GIT)` | POST /applications/public | write | 201 uuid/domains; alternate 200 message |
| `create(GITHUB_APP)` | POST /applications/private-github-app | write | same |
| `create(GITEA_APP)` | POST /applications/private-gitea-app | write | same |
| `create(DEPLOY_KEY)` | POST /applications/private-deploy-key | write | same |
| `create(DOCKERFILE)` | POST /applications/dockerfile | write | same |
| `create(DOCKER_IMAGE)` | POST /applications/dockerimage | write | same |
| `applications().update(uuid, configuration)` | PATCH /applications/{uuid} | write | 200 uuid or alternate message |
| `applications().delete(uuid, options)` | DELETE /applications/{uuid} | delete | 200 queued message |
| `applications().start(uuid, options)` | POST /applications/{uuid}/start | deploy | 200 message/deployment_uuid |
| `applications().restart(uuid)` | POST /applications/{uuid}/restart | deploy | 200 message/deployment_uuid |
| `applications().stop(uuid, options)` | POST /applications/{uuid}/stop | deploy | 200 queued message |

Official docs: [list](https://coolify.io/docs/api/endpoints/applications/list-applications), [get](https://coolify.io/docs/api/endpoints/applications/get-application-by-uuid), [public Git](https://coolify.io/docs/api/endpoints/applications/create-public-application), [GitHub App](https://coolify.io/docs/api/endpoints/applications/create-private-github-app-application), [Gitea App](https://coolify.io/docs/api/endpoints/applications/create-private-gitea-app-application), [deploy key](https://coolify.io/docs/api/endpoints/applications/create-private-deploy-key-application), [Dockerfile](https://coolify.io/docs/api/endpoints/applications/create-dockerfile-application), [image](https://coolify.io/docs/api/endpoints/applications/create-dockerimage-application), [update](https://coolify.io/docs/api/endpoints/applications/update-application-by-uuid), [delete](https://coolify.io/docs/api/endpoints/applications/delete-application-by-uuid), [start](https://coolify.io/docs/api/endpoints/applications/start-application-by-uuid), [stop](https://coolify.io/docs/api/endpoints/applications/stop-application-by-uuid), [restart](https://coolify.io/docs/api/endpoints/applications/restart-application-by-uuid).

Bearer authentication and Accept application/json apply throughout. Creation/update send JSON; execution actions are bodyless POST with encoded query options. GET start/stop/restart routes explicitly reject mutation and are unused. Scope is team/resource restricted. Placement, use of team credentials/build servers, environment configuration and sensitive values have additional policy checks. Instant deployment on create/update requires deploy as well as write. Delete route middleware requires delete despite a stale OpenAPI permission description.

Read metadata exposes id (Long, hidden by the inspected controller and therefore normally null), uuid/name/description/fqdn/status/build_pack/git_repository/git_branch (String), and environment_id (Long). Unknown statuses/build packs remain strings; missing/redacted values remain null. Nested settings/resources, logs, credential fields and configuration snapshots are ignored even with sensitive permission. List supports exact tag filtering but no documented pagination.

### Creation and configuration

All origins require project_uuid/server_uuid and at least one environment_name/environment_uuid. Upstream searches environment name first. destination_uuid is needed for multiple destinations. Git origins require repository/branch/build_pack, plus github_app_uuid, gitea_app_uuid, or private_key_uuid for their private mode. GitHub/Gitea sources and SSH keys must already exist with appropriate access. The public/custom-host origin alone accepts git_https_username/password. Dockerfile-only requires base64 Dockerfile; Docker image requires docker_registry_image_name. No client-side encoding, remote source creation, or server provisioning is inferred.

ApplicationConfiguration covers source references; name/description; domains/noindex and typed Compose service-domain entries; build pack and static image; Git/registry references and credentials; build/start/install commands; ports/network aliases; directories and Dockerfile/Compose configuration; health-check fields (including controller-verified cmd type and integer port); resource limits; labels/container options; deployment hooks; webhook secrets; HTTP basic auth/hash costs; redirect/domain flags; preview template/restart count; and the controller's application-setting fields for Git, queue cancellation, cache/build secrets, environment display, image retention/scanning, proxy, GPU and container naming. Documented integer fields retain integer types; limits_cpus remains a string. Detailed ranges, regexes, command restrictions, normalization and cross-field/server rules remain authoritative upstream.

Presence flags preserve omitted/null/false/zero/empty-list distinctions. Lists are immutable snapshots without null entries. Null does not universally clear a remote field: some settings convert it to false, ignore it or reject it. Sending both GitHub/Gitea source fields is rejected locally. The server supports only a restricted set of source transitions. Update rejects creation-only private_key_uuid, tags, autogenerate_domain and docker_compose_raw instead of silently ignoring them. Top-level domains are not appropriate for Compose build packs; use docker_compose_domains. Dockerfile and custom Nginx content must be base64 where required; raw Compose content follows its separate server contract.

Creation sends instant_deploy=false when omitted. Normal success requires 201 plus nonblank UUID. With explicit instant deployment, the controller can return 200 with a message after creating a resource and skipping its deployment; the SDK retains this alternate outcome without a UUID. PATCH expects 200 (not 201) and may likewise return message-only after applying changes. No follow-up read or fabricated full resource is used. Other undocumented success statuses fail as HTTP errors. Standard failures include 400/401/403/404/409/422/429/5xx; shared transport preserves unexpected statuses without bodies.

### Actions, cleanup and uncertainty

Start sends force=false/instant_deploy=false by default. Restart queues restart_only. Queue-full produces 429; skipped start/restart can return an existing deployment UUID with a message. These acknowledgements neither guarantee new work nor completed deployment. Stop dispatches work and explicitly sends docker_cleanup=false by default (upstream true); callers can opt in.

Delete soft-deletes the application and dispatches DeleteResourceJob. The SDK sends all five cleanup options explicitly: delete_configurations=false, delete_volumes=false, docker_cleanup=false, delete_connected_networks=false, delete_backups=false. The first four override upstream true defaults. Explicit options can remove data, networks, configurations and server/S3 backups. Even all-false deletion changes remote state and queues work; it is not a dry run. No preflight, detach orchestration or automatic retry is added.

Create/update can queue DNS work, Compose file loading or deployment and can persist state before a later failure. Timeout/decoding failure never establishes that the write did not occur. No idempotency guarantee, automatic retries or job polling is asserted. Previews, tags, additional destinations, cloning, move/migration, rollback and logs remain separate resource scopes. No running Coolify release was tested.

## Application environment-variable contract reference

Inspected on 2026-12-08 at [0cdea003be0c681baa38021f3e5087125c0ef9d9](https://github.com/coollabsio/coolify/tree/0cdea003be0c681baa38021f3e5087125c0ef9d9): [ApplicationsController](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/ApplicationsController.php), [EnvironmentVariable model](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Models/EnvironmentVariable.php), [key validation/normalization](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Support/ValidationPatterns.php), [routes](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/routes/api.php), and [OpenAPI](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/openapi.json).

All SDK methods below are under `applications().environmentVariables()`. Paths are relative to `/api/v1`.

| Operation | Method/path | Permission | Success |
|---|---|---|---|
| `list(applicationUuid)` | GET /applications/{uuid}/envs | read | 200 array |
| `create(applicationUuid, request)` | POST /applications/{uuid}/envs | write | 201 uuid |
| `update(applicationUuid, request)` | PATCH /applications/{uuid}/envs | write | 201 variable metadata |
| `upsertAll(applicationUuid, requests)` | PATCH /applications/{uuid}/envs/bulk | write | 201 array |
| `delete(applicationUuid, variableUuid)` | DELETE /applications/{uuid}/envs/{env_uuid} | delete | 200 message |

Official docs: [list](https://coolify.io/docs/api/endpoints/applications/list-envs-by-application-uuid), [create](https://coolify.io/docs/api/endpoints/applications/create-env-by-application-uuid), [update](https://coolify.io/docs/api/endpoints/applications/update-env-by-application-uuid), [bulk](https://coolify.io/docs/api/endpoints/applications/update-envs-by-application-uuid), [delete](https://coolify.io/docs/api/endpoints/applications/delete-env-by-application-uuid).

Bearer authentication and Accept application/json apply throughout; POST/PATCH use JSON. The controller scopes every application by team/token access and authorizes view or manageEnvironment. Sensitive values additionally depend on token/resource permissions; a write token does not imply secret disclosure. DELETE checks variable ownership within the selected application. Shared team/project/environment/server variable endpoints are outside this delivery.

List returns regular variables followed by previews, sorted by id within each group, without documented pagination. SDK metadata includes uuid, key, value, real_value, comment and version (String), plus is_preview/is_literal/is_multiline/is_shown_once/is_runtime/is_buildtime/is_shared (Boolean). Missing/redacted fields remain null. Database/resource linkage IDs, dates and extra fields are ignored. Value and resolved value are sensitive explicit accessors; all text representations are redacted. The SDK does not reconstruct hidden values or resolve shared references.

Key is required by controller validation despite incomplete OpenAPI required declarations. The SDK rejects blank/control-containing keys and otherwise transmits them unchanged. Coolify normalizes spaces and validates syntax/length. Update uses the key and is_preview selector (default false), not env_uuid; it neither renames nor moves a variable between regular and preview scopes. Value is optional/nullable despite the update documentation marking it required. Omitted value/comment are distinct from explicit null/empty. Literal/multiline/shown-once/runtime/buildtime flags are sent only when supplied; explicit false is retained. Server defaults for creation are preview/literal/multiline/shown-once false and runtime/buildtime true; regular creation can also create a preview copy through model hooks. Preview synchronization is not orchestrated by the SDK.

The model preserves an existing shown-once lock even if false is supplied; replacement values remain writable. Locks and shared references can hide value/real_value despite sensitive permissions. Create returns only UUID. Individual update returns a variable object (201); bulk returns an array (201), not a single object or 200 response. Mutation metadata requires UUID acknowledgement; create/delete require nonblank UUID/message. Incompatible known types, missing acknowledgement, invalid roots or non-JSON success content fail safely without retaining sensitive parser causes.

Bulk sends one nonempty `{data:[...]}` object, preserving item order and duplicates. Each item is an upsert by normalized key/preview; omitted fields preserve existing values, while new entries receive server defaults. The controller validates and saves each item sequentially; earlier changes can persist before a later 422/other failure. A batch is not transactional, and responses must not be interpreted as exactly-once execution. Deletion permanently removes the selected variable record and does not automatically delete its counterpart in the other preview scope.

Expected failures include 400 for missing batch data, 401/403 access failures, 404 missing application/variable, 409 duplicate creation, 422 validation errors, 429 rate limiting and 5xx failures. All unexpected statuses are preserved; response bodies are excluded from diagnostics. No SDK retries, deployment/polling, rollback, reference expansion, or real-instance operations are included. These routes save configuration; their acknowledgements do not establish that running containers use new values. A timeout/invalid acknowledgement after a write leaves an uncertain outcome.

## Application storage and backup contract reference

Inspected on 2026-12-08 at [0cdea003be0c681baa38021f3e5087125c0ef9d9](https://github.com/coollabsio/coolify/tree/0cdea003be0c681baa38021f3e5087125c0ef9d9): [ApplicationsController](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/ApplicationsController.php), [VolumeBackupsController](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/VolumeBackupsController.php), [LocalPersistentVolume](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Models/LocalPersistentVolume.php), [LocalFileVolume](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Models/LocalFileVolume.php), [ScheduledVolumeBackup](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Models/ScheduledVolumeBackup.php), [archive deletion](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Actions/Shared/DeleteScheduledVolumeBackup.php), [routes](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/routes/api.php), and [OpenAPI](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/openapi.json).

Methods below are under `applications().storages()`; paths are relative to `/api/v1`.

| Operation | Method/path | Permission | Success |
|---|---|---|---|
| `list(applicationUuid)` | GET /applications/{uuid}/storages | read | 200 persistent_storages/file_storages |
| `createPersistent` / `createFile` | POST /applications/{uuid}/storages | write; deploy for some file effects | 201 typed storage |
| `updatePersistent` / `updateFile` | PATCH /applications/{uuid}/storages | write; deploy for changed content | 200 typed storage |
| `delete(applicationUuid, storageUuid)` | DELETE /applications/{uuid}/storages/{storage_uuid} | delete | 200 message |
| `setBackupSchedule` | PUT /applications/{uuid}/storages/{storage_uuid}/backups | write; deploy when stopping containers | 201 created or 200 replaced schedule |
| `runBackup` | POST /applications/{uuid}/storages/{storage_uuid}/backups/run | write and deploy | 200 schedule uuid/message |
| `deleteBackupScheduleAndArchives` | DELETE /applications/{uuid}/storages/{storage_uuid}/backups | delete | 200 message |

Official docs: [list](https://coolify.io/docs/api/endpoints/applications/list-storages-by-application-uuid), [create](https://coolify.io/docs/api/endpoints/applications/create-storage-by-application-uuid), [update](https://coolify.io/docs/api/endpoints/applications/update-storage-by-application-uuid), [delete](https://coolify.io/docs/api/endpoints/applications/delete-storage-by-application-uuid), [schedule](https://coolify.io/docs/api/endpoints/applications/set-application-storage-backup-schedule), [run](https://coolify.io/docs/api/endpoints/applications/run-application-storage-backup), [delete schedule](https://coolify.io/docs/api/endpoints/applications/delete-application-storage-backup-schedule).

All operations use Bearer authentication, Accept application/json and shared team/token access restrictions. POST/PATCH/PUT with a payload send JSON; run/delete are bodyless. Storage mutations authorize update/delete on the application. Additional deploy permission applies to content changes and paths outside the resource directory, and backup schedules stopping containers. New S3 destinations require useTeamCredentials policy; destinations must be usable and belong to the team. No controller or SDK authorization bypass is assumed.

### Storage contracts

List has no documented pagination and returns two arrays sorted by id. Persistent metadata exposes id (Long), uuid/name/mount_path/host_path (String), is_preview_suffix_enabled (Boolean). File metadata exposes id, uuid/fs_path/mount_path/content and is_directory/is_host_file/is_based_on_git/is_preview_suffix_enabled/is_binary/is_too_large. Unknown fields, linkage IDs and dates are ignored; missing properties remain null. File content can be hidden or replaced with binary/size placeholders. Explicit accessors may be sensitive; all text representations redact content.

Create persistent requires name and mount_path, sends type=persistent, and lets Coolify prefix the name with application UUID. File modes send type=file and explicit is_directory/is_host_file flags. Managed files accept optional content/fs_path; directory and host-file modes require fs_path. The SDK rejects supplied content for nonmanaged modes. The controller also verifies paths, existence, collisions, host permissions and resource restrictions. No caller-local filesystem validation or path normalization is performed.

PATCH selects via uuid or id in the body alongside type, not a path storage UUID. StorageReference enforces exactly one selector. Persistent updates allow name/mount_path/is_preview_suffix_enabled; file updates allow mount_path/content/is_preview_suffix_enabled. Unset fields are omitted and false is preserved. Explicit null/empty content is retained; path/name inputs must be nonblank when supplied. Read-only Compose/Git-managed definitions accept only suffix changes and may reject deletion. Mutation responses require UUID or positive ID evidence; no follow-up GET is performed.

File content changes can persist before ServerStorageSaveJob writes the remote file; 200 is not proof of write completion. Creating a file/directory can inspect or write remote paths. Deletion checks application ownership, read-only policy and absence of scheduled backups. Managed file/directory removal can delete remote data; outside resource paths are protected upstream. Persistent metadata deletion does not guarantee physical Docker-volume removal. The SDK never automatically deletes schedules/archives or orchestrates cleanup to force success.

### Backup contracts

Schedules apply to persistent volumes and directory storages, excluding managed/host single files. Frequency is required and may be cron or a server-supported human expression. PUT replacement supports enabled, save_s3, disable_local_backup, stop_during_backup, primary/list S3 UUIDs, local/S3 amount/day/storage retention, timeout and missing-backup notification days. SDK types are Boolean/Integer/String, snapshotted List<String> destinations and BigDecimal storage limits. Server ranges are checked locally for unambiguous numeric limits; cron/path/remote-state rules remain upstream.

Omitted enabled becomes true, save_s3/disable_local_backup/stop_during_backup false, retention amount 7 and day/storage limits zero. Thus replacement can reset existing options. Timeout and notification fields are applied only when present, retaining existing values/defaults otherwise. save_s3 requires at least one usable destination; a supplied primary must be in a supplied destination list. Disabling local backups requires S3. Replacements synchronize S3 destinations rather than merge lists. Unknown response storage types remain strings; metadata is nullable when omitted while required acknowledgement identifiers/message/frequency are validated. Schedule responses contain no S3 credentials.

Run requires an existing schedule and dispatches VolumeBackupJob. Its uuid identifies the schedule, not a completed backup execution/archive. It can enqueue work even when the regular schedule is disabled; the SDK adds no polling or automatic request repetition. Backup schedule deletion calls DeleteScheduledVolumeBackup with local/S3 archive deletion enabled and no API option to preserve them. It acquires a lock and rejects queued/running/recovery or pending-cleanup work with 409. Cleanup can perform remote file/S3 deletion before a later error, so an error does not imply zero effects. The explicit SDK name is deleteBackupScheduleAndArchives.

Errors include 400/401/403/404/409/422/429/5xx. All unexpected statuses are preserved, and sensitive response bodies/parser causes stay out of diagnostics. No retry, restore, archive browsing, S3 provisioning, database/service backup API, transaction guarantee or real-instance validation is included. Timeouts and invalid responses after writes leave the outcome uncertain.

## Manage application previews contract reference

See [the previews endpoint inventory](application-previews.md) for implemented operations and fixed official contract references. Local HTTPS tests validate SDK behavior only; no running Coolify release is claimed compatible.

## Manage application tags contract reference

See [the tags endpoint inventory](application-tags.md) for implemented operations and fixed official contract references. Local HTTPS tests validate SDK behavior only; no running Coolify release is claimed compatible.

## Manage additional application destinations contract reference

See [the destinations endpoint inventory](application-destinations.md) for implemented operations and fixed official contract references. Local HTTPS tests validate SDK behavior only; no running Coolify release is claimed compatible.

## Unified inventory contract reference

See [the unified inventory endpoint](resources.md) for `client.resources().list()`, its immutable common metadata,
open application/service/database types, environment associations and timestamps. The contract is available since
`0.1.0-alpha.3`; documentation review and local HTTPS tests do not establish real-instance
compatibility.
## Teams contract reference

See [the Teams endpoint inventory](teams.md) for the six approved operations, field coverage, permissions,
numeric/root-team identifiers and fixed official contract references. These operations are available since
`0.1.0-alpha.3`. Local HTTPS tests validate SDK behavior only.

## Standalone database contract reference

See [the database endpoint inventory](databases.md) for the eight approved creation engines, list/get,
start/stop/restart, deletion with explicit cleanup choices and native backup operations. These contracts are available
since `0.1.0-alpha.3`. Source review and local HTTPS tests
do not establish real Coolify compatibility.

## Services contract reference

See [the Services endpoint inventory](services.md) for stack list/get, one-click or Docker Compose creation,
start/stop/restart, explicit deletion choices and service environment-variable management. These contracts are available
since `0.1.0-alpha.3`. Local HTTPS tests and source review do not
establish real Coolify compatibility.

## Runtime logs and deployment observability

See [runtime log contracts](runtime-logs.md) for application/database log reads and supported line/timestamp/container
selection. See [deployment observability](deployment-observability.md) for raw log snapshots, nullable upstream timestamps,
permissions and compatibility details. These APIs are available since `0.1.0-alpha.3` and do not implement
automatic refresh or claim real-instance compatibility.
## Validation matrix

| Validation | Result |
|---|---|
| Official source/OpenAPI review | Separate fixed read/write references above |
| Local contract tests | WireMock over HTTPS, including authentication, errors, malformed responses, timeout, interruption, TLS rejection, redirects, and concurrency |
| Maintainer-reported local instance | Testing reported on 2026-12-11; exact Coolify version and operation coverage not supplied |
| Documented version-specific coverage | Limited v4.7.10 local reads below; no blanket compatibility claim |

Limited local evidence recorded on 2026-12-16: the [opt-in lab](../../build-tools/local-coolify/README.md) ran Coolify
v4.7.10 with SDK `0.1.0-alpha.4-SNAPSHOT` at integrated commit `fefc58bd20251f284b9a0d8644e9e67414074f4d`.
Authenticated `GET /projects`, `GET /servers` and `GET /resources` decoded successfully over verified HTTPS on Java
17.0.2 and Microsoft OpenJDK 21.0.12. Public health returned 200. This establishes only the listed read coverage;
database creation, all-engine coverage, lifecycle, deletion, deployment and backup flows remain unverified.

Local mock tests validate SDK behavior against inspected contracts; they do not establish real-instance compatibility.
The maintainer's local test report is separate from CI evidence and does not establish coverage of every SDK operation.
