# Application destination associations

This contract covers primary/additional application destination listing and attaching/detaching an existing additional
destination. It does not provision or delete Docker destinations, migrate applications, move projects/environments,
deploy containers, or manage server networks.

## References and verification

Reviewed on 2026-12-08 against the official
[list](https://coolify.io/docs/api/endpoints/applications/list-application-destinations),
[add](https://coolify.io/docs/api/endpoints/applications/add-application-destination), and
[remove](https://coolify.io/docs/api/endpoints/applications/remove-application-destination) API documentation and upstream
commit `0cdea003be0c681baa38021f3e5087125c0ef9d9`:

- [Routes](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/routes/api.php)
- [ApplicationsController](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/ApplicationsController.php)
- [Application model](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Models/Application.php)
- [Generated OpenAPI](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/openapi.json)

The controller supplies response fields omitted from generated OpenAPI. The model supplies placement restrictions.
These are source/documentation references, not evidence of runtime compatibility. Local HTTPS WireMock contract tests
exercise the SDK; no real Coolify version, infrastructure operation, or multi-server deployment has been tested.

## Implemented endpoint inventory

Paths below are relative to `/api/v1`. All use Bearer authentication; token abilities do not bypass team/resource policies.

| SDK operation | Method and path | Token ability | Successful response |
| --- | --- | --- | --- |
| `list(applicationUuid)` | `GET /applications/{uuid}/destinations` | `read` | 200 JSON array |
| `add(applicationUuid, request)` | `POST /applications/{uuid}/destinations` | `write` | 201 `{message, uuid}` |
| `remove(applicationUuid, destinationUuid)` | `DELETE /applications/{uuid}/destinations/{destination_uuid}` | `delete` | 200 `{message}` |

Application identifiers are path segments. Add sends exactly `{"destination_uuid":"existing-destination"}` as JSON;
the endpoint rejects other fields. Remove sends no body. The shared transport handles HTTPS, TLS verification,
authentication, JSON, independently encoded URI segments, timeout and common failure translation.

## Metadata and acknowledgements

`ApplicationDestination` exposes `uuid`, `name`, nullable `network`, nullable `serverUuid`, numeric `serverId`,
and `isPrimary`. The controller lists the primary destination first when present, then additional networks. It can return
an empty array when neither exists. The SDK preserves server ordering and does not synthesize a primary entry.
Missing metadata fields remain null; `Long` and `Boolean` distinguish missing fields from zero/false. Lists are immutable.

`AddApplicationDestinationRequest` contains only `destinationUuid`. `AddApplicationDestinationResponse` requires a nonblank
message and destination UUID; `RemoveApplicationDestinationResponse` requires a nonblank message. The SDK does not match
literal acknowledgement wording. Unknown additive JSON fields are ignored, while incompatible known-field types,
malformed JSON, wrong root shapes and incomplete acknowledgements fail with `CoolifySerializationException`.
Representations redact metadata, identifiers and server messages.

The SDK treats identifiers as opaque: null, blank values, whitespace, control characters, `.` and `..` are rejected
without a network call; remaining characters are preserved and path values are encoded by the transport. No UUID-format
assumption, trimming, local resource lookup or placement inference is performed.

## Ownership, permissions and placement

The controller resolves the application through the authenticated token's team. List requires application `view` policy;
both writes require application `update` policy. Add resolves a standalone Docker destination belonging to that team,
checks that its server can host resources and authorizes `placeResource` on that server. Remove resolves a standalone
Docker destination belonging to the team and verifies the application association.

Add rejects the following with 422:

- The primary destination or a destination already attached.
- Any destination on the primary server, or on a server already represented by another additional association.
- Docker Compose applications.
- Applications with persistent storage, because volumes are not shared between servers.
- A Traefik/Caddy mismatch between the primary server and target server. The model compares these two routing proxy
  types specifically; the SDK does not generalize that check to every proxy configuration.

Remove rejects the primary destination with 422. An unknown or unattached destination is 404, including a repeat removal.
The SDK leaves these checks to upstream because local metadata can be stale and does not replace server authorization.

## Effects, errors and completion

Add writes an additional-network association with a server ID and records `api.application.destination_added` in audit
history. Remove detaches that association and records `api.application.destination_removed`. The inspected methods do
not issue remote commands, start deployment, stop containers, delete Docker networks, transfer volumes, or clean up
resources already deployed on an additional server. Association changes affect later application operations. A successful
acknowledgement confirms the association request, not workload readiness or removal of deployed containers.

These endpoints complete synchronously at the association layer and return no job/activity identifier. No completion
polling is performed. No idempotency guarantee is documented: duplicate add is 422 and repeated remove can be 404.
The SDK never retries these writes automatically.

Documented controller errors include invalid token/team (400/401 through shared authentication), missing application or
destination (404), and validation/placement restrictions (422). Authorization middleware/policies can return 403;
rate limits and server failures still apply. Any status other than the operation's exact expected success status becomes
`CoolifyApiException`, preserving the status without retaining response bodies, secrets, headers or server messages.
Redirects are not followed. Transport failures use the common connection exception hierarchy.

## Usage

```java
import dev.joaoqueiroz.coolify4j.resource.application.destination.AddApplicationDestinationRequest;
import dev.joaoqueiroz.coolify4j.resource.application.destination.ApplicationDestinations;

ApplicationDestinations destinations = client.applications().destinations();
var currentDestinations = destinations.list("application-uuid");

// Mutates application placement associations; the destination must already exist.
var attached = destinations.add("application-uuid",
        new AddApplicationDestinationRequest("existing-destination-uuid"));
var detached = destinations.remove("application-uuid", "existing-destination-uuid");
```

The client returns the same stateless resource instance, sharing its immutable transport. Local tests cover concurrent
reads, exact method/path/body/status contracts, nullable metadata, immutable lists, URI encoding, invalid inputs,
strict acknowledgements, authentication, safe failures, and no retries, redirects or implicit deployment requests.
