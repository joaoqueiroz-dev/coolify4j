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

Project fields: `id` (integer, represented as Long), `uuid`, `name`, `description` (strings). The controller selects these four fields and scopes by token team; shared middleware applies access restrictions. No pagination is documented for this operation.

The schema does not declare required properties or fully describe nullable values. SDK fields therefore allow missing/null values. Unknown fields are ignored; incompatible known-field types, non-object array elements, a null/non-array root, and trailing JSON content are rejected.

The endpoint OpenAPI explicitly documents 400 and 401 failures. Shared middleware can also return authorization and rate-limit failures. The SDK preserves any unexpected HTTP status, including redirects and 5xx, in `CoolifyApiException`; it does not infer causes from human-readable messages. A 404 may indicate an unavailable route rather than a missing project.

The [lookup documentation](https://coolify.io/docs/api/endpoints/projects/get-project-by-uuid), OpenAPI, and controller were checked on the same date and revision. Lookup explicitly documents 400, 401, and 404; the controller returns 404 when no project matches the token team and identifier, authorizes view access, and loads environments. The SDK exposes only the four existing metadata fields; nested environments are ignored until a separate model contract is approved. Both operations require read permission in the routes. Object decoding rejects arrays, scalars, null roots, malformed JSON, incompatible known-field types, and trailing content. No additional required response fields are inferred from the incomplete schema.

The lookup identifier is validated before HTTP execution and encoded as one path segment. Empty/blank values, whitespace, controls, and dot segments are rejected without echoing the supplied value. No RFC 4122 UUID shape is required. A 404 remains an explicit HTTP error, never null or an empty model.

This is a synchronous read operation without a deployment or polling phase. No stronger idempotency or consistency guarantee is asserted. The SDK adds no retries.

## Validation matrix

| Validation | Result |
|---|---|
| Official source/OpenAPI review | Reference commit above |
| Local contract tests | WireMock over HTTPS, including authentication, errors, malformed responses, timeout, interruption, TLS rejection, redirects, and concurrency |
| Real Coolify installation | Not tested |
| Tested Coolify releases | None |

Local mock tests validate SDK behavior against inspected contracts; they do not establish real-instance compatibility.
