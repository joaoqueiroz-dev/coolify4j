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

## Validation matrix

| Validation | Result |
|---|---|
| Official source/OpenAPI review | Separate fixed read/write references above |
| Local contract tests | WireMock over HTTPS, including authentication, errors, malformed responses, timeout, interruption, TLS rejection, redirects, and concurrency |
| Real Coolify installation | Not tested |
| Tested Coolify releases | None |

Local mock tests validate SDK behavior against inspected contracts; they do not establish real-instance compatibility.
