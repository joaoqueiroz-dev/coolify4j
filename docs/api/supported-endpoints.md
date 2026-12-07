# Supported endpoints and compatibility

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

## Validation matrix

| Validation | Result |
|---|---|
| Official source/OpenAPI review | Separate fixed read/write references above |
| Local contract tests | WireMock over HTTPS, including authentication, errors, malformed responses, timeout, interruption, TLS rejection, redirects, and concurrency |
| Real Coolify installation | Not tested |
| Tested Coolify releases | None |

Local mock tests validate SDK behavior against inspected contracts; they do not establish real-instance compatibility.
