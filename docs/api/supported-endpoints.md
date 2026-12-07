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

Project fields: `id` (integer, represented as Long), `uuid`, `name`, `description` (strings). The controller selects these four fields and scopes by token team; shared middleware applies access restrictions. No pagination is documented for this operation.

The schema does not declare required properties or fully describe nullable values. SDK fields therefore allow missing/null values. Unknown fields are ignored; incompatible known-field types, non-object array elements, a null/non-array root, and trailing JSON content are rejected.

The endpoint OpenAPI explicitly documents 400 and 401 failures. Shared middleware can also return authorization and rate-limit failures. The SDK preserves any unexpected HTTP status, including redirects and 5xx, in `CoolifyApiException`; it does not infer causes from human-readable messages. A 404 may indicate an unavailable route rather than a missing project.

This is a synchronous read operation without a deployment or polling phase. No stronger idempotency or consistency guarantee is asserted. The SDK adds no retries.

## Validation matrix

| Validation | Result |
|---|---|
| Official source/OpenAPI review | Reference commit above |
| Local contract tests | WireMock over HTTPS, including authentication, errors, malformed responses, timeout, interruption, TLS rejection, redirects, and concurrency |
| Real Coolify installation | Not tested |
| Tested Coolify releases | None |

Local mock tests validate SDK behavior against inspected contracts; they do not establish real-instance compatibility.
