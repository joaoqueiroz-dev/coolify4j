# Unified resource inventory

Inspected on 2026-12-10 at upstream commit
[`1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb`](https://github.com/coollabsio/coolify/tree/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb).
This is a source reference, not a tested Coolify release. The inventory is available since `0.1.0-alpha.3`.
See the [validation matrix](supported-endpoints.md#validation-matrix) for the maintainer's local test report and its limits.

## References

- Official [resource listing](https://coolify.io/docs/api/endpoints/resources/list-resources),
  [authorization](https://coolify.io/docs/api/authorization) and [permissions](https://coolify.io/docs/api/permissions).
- Pinned [controller](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Controllers/Api/ResourcesController.php),
  [routes](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/routes/api.php),
  [OpenAPI](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/openapi.json) and
  [serialization helpers](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/bootstrap/helpers/api.php).

## Endpoint inventory

| SDK operation | Method and path | Token ability | Success |
|---|---|---|---|
| `client.resources().list()` | GET /api/v1/resources | read | 200 JSON array of common resource metadata |

The request uses the configured complete Bearer token and Accept application/json, with no query parameters or body.
No filters or pagination are documented for the inspected endpoint. One request combines the visible applications,
service stacks and standalone databases instead of requiring three separate resource listings. It does not replace
project/environment discovery or resource-specific detail operations.

The controller obtains the token team, authorizes `Project.viewAny`, loads that team's projects and collects their
applications, services and database types. Shared access restrictions still apply; a limited token does not become
team-wide merely by using this endpoint. The SDK performs no permission preflight, filtering, grouping or sorting.
Response order is preserved without promising a stable server order.

## Public metadata

`Resource` deliberately exposes only these shared fields:

| Accessor | JSON field | Java type |
|---|---|---|
| uuid | uuid | String |
| name | name | String |
| description | description | String |
| type | type | String |
| status | status | String |
| environmentId | environment_id | Long |
| createdAt | created_at | String |
| updatedAt | updated_at | String |

The discriminator is `type`: examples include `application`, `service` and `standalone-postgresql` (not the database
detail endpoint's `database_type`). It remains an open string so unknown resource types and new engines survive decoding.
Status is likewise unchanged and may include health/exclusion suffixes; it reflects server-reported aggregate state,
not a live health check. Timestamp strings are retained exactly without timezone conversion, format assumptions or
invented duration calculations. Environment IDs can be matched against environment metadata for consumer-side grouping.

No response properties are declared required in the inspected schema. Missing and explicit-null fields therefore remain
null instead of fabricated IDs, names, statuses or timestamps. Unknown additive fields are ignored. Resource-specific
credentials, Compose files, connection URLs and nested objects can occur in upstream payloads but are not mapped into
this common model. `Resource.toString()` redacts all metadata; explicit getters still expose the selected values.

The result list is immutable, including empty results. The model contains only immutable scalar values, and the facade
keeps one stateless resource implementation over its existing shared transport. Instances may be reused across threads;
there is no SDK cache or mutable per-call inventory state.

## Errors and execution behavior

Official responses document 400 and 401 failures; shared policy/rate-limit middleware can additionally deny or throttle
access. The SDK preserves unexpected HTTP statuses, including 403, 404, 429, redirects and 5xx, in `CoolifyApiException`
without retaining response bodies or headers. Unexpected success codes are rejected too: listing specifically expects 200.

Malformed JSON, null/non-array roots, non-object array entries, incompatible known-field types and trailing content fail
as safe serialization errors. A failed request is never converted to an empty inventory. No SDK retry, automatic
pagination, background refresh or polling is added. This is a synchronous read with no asynchronous deployment phase;
no stronger consistency or idempotency guarantees are claimed beyond the inspected contract.

Local WireMock HTTPS tests cover mixed resource kinds, exact wire contract/authentication, nullable and unknown metadata,
secret-field omission/redacted representations, immutable results, strict decoding, HTTP failures, redirects, request
timeouts and concurrent reads. These tests verify SDK behavior against inspected contracts only; no real Coolify version
has been declared compatible. Updating Boreal's Maven Central dependency follows a separately authorized publication.
