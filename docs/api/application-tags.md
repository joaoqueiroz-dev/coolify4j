# Application tag associations

This resource manages tags assigned to one application. It does not implement global team-tag CRUD,
service tags, or deployment selection by tag. Application filtering remains available through
`applications().listByTag(name)`.

## Verified sources and endpoint inventory

Reviewed on 2026-12-08 against official API documentation and upstream commit
`0cdea003be0c681baa38021f3e5087125c0ef9d9`. Sources:

- [ApplicationsController](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/ApplicationsController.php)
- [HandlesTagsApi](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/Concerns/HandlesTagsApi.php)
- [TagsController serialization](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Http/Controllers/Api/TagsController.php)
- [Routes and permission middleware](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/routes/api.php)
- [Application model](https://github.com/coollabsio/coolify/blob/0cdea003be0c681baa38021f3e5087125c0ef9d9/app/Models/Application.php)
- [Official list documentation](https://coolify.io/docs/api/endpoints/applications/list-tags-by-application-uuid)
- [Official assignment documentation](https://coolify.io/docs/api/endpoints/applications/create-tag-by-application-uuid)
- [Official removal documentation](https://coolify.io/docs/api/endpoints/applications/delete-tag-by-application-uuid)

Paths below are relative to `/api/v1`. All operations use the configured Bearer token, team scope,
resource access restrictions, and server-side authorization.

| SDK method | HTTP endpoint | Permission and policy | Success |
| --- | --- | --- | --- |
| `tags().list(applicationUuid)` | `GET /applications/{uuid}/tags` | `read`; resource `view` | 200 tag array |
| `tags().assign(applicationUuid, name)` | `POST /applications/{uuid}/tags` | `write`; resource `update` | 201 tag array |
| `tags().assignAll(applicationUuid, names)` | Same POST, batch body | Same | 201 tag array |
| `tags().remove(applicationUuid, tagUuid)` | `DELETE /applications/{uuid}/tags/{tag_uuid}` | `delete`; resource `update` | 200 JSON message |

There are three endpoints. `assign` and `assignAll` are alternate request forms for one operation.
The implemented endpoints have been exercised only with local WireMock HTTPS fixtures. No running
Coolify release has been tested; source review does not establish release compatibility.

## Request and response semantics

GET returns the application's assigned tags, including an empty array when none are assigned.
`ApplicationTag` contains required `uuid` and `name` strings and optional `createdAt`/`updatedAt` strings.
Timestamps retain the server's representation. Unknown response fields are ignored; missing required
metadata, incompatible known types, null list elements and malformed envelopes raise a safe
`CoolifySerializationException`. Lists and tag records are immutable snapshots. Object representations
redact metadata and acknowledgement content.

`assign` sends only `{"tag_name":"name"}`. `assignAll` sends only `{"tag_names":["name", "other"]}`.
Upstream rejects both properties together, unknown body properties, an empty batch, and non-string
names with 422. The SDK exposes separate methods so it cannot construct the mutually exclusive fields
in one request. It rejects null/blank names, names shorter than two Unicode code points, control
characters, empty/null batches and null elements before making a request. Opaque identifiers must be
nonblank and contain no whitespace, controls or standalone dot segments; path segments are encoded
by the shared transport.

The SDK sends names unchanged, including surrounding spaces, case, markup and duplicates. At the
reviewed commit, the server applies PHP `strip_tags`, `trim`, and `strtolower`, deduplicates normalized
names, and requires at least two characters after sanitization. The SDK deliberately does not
approximate PHP sanitization or case conversion in Java: a name accepted locally can still fail
server validation. The application-specific trait does not declare the global tag endpoint's
255-character maximum, so the SDK adds no such limit here.

The server creates a team tag when its normalized name does not exist, reuses an existing team tag
otherwise, and assigns using `syncWithoutDetaching`. Existing application assignments remain.
HTTP 201 returns **all currently assigned tags** after refresh, including pre-existing assignments;
it does not identify which requested name created a tag, reused one, or was already assigned. Result
order and cardinality are not a mapping to the request. The SDK preserves that server result without
inventing per-name outcomes. There is no documented transaction or batch atomicity guarantee.

Removal selects the tag by UUID in the token's team, requires an existing association, detaches it,
and returns the nonblank server message. The inspected trait explicitly keeps the team tag even
without any remaining resources. General [tag UI guidance](https://coolify.io/docs/core/automation/tags/manage-tags)
describes automatic removal of unused tags; this SDK contract follows the inspected API implementation
and does not add a global tag deletion request. Missing application, tag, or association produces 404.
The generated API documentation describes an empty 200 DELETE response, but the inspected source
actually returns `{"message":"Tag removed."}`. The SDK requires that acknowledgement and does not
invent success from an empty body.

## Errors, security and execution

The documented endpoint errors include 400 invalid token, 401 unauthenticated, 404 not found, and
422 assignment validation failure. Authentication, permission and resource policies can also return
403; rate limits and server failures remain ordinary HTTP errors. The shared exception exposes status
without retaining a response body that might contain sensitive data. Unexpected success statuses are
errors rather than alternate successes. The shared client preserves TLS verification, encodes paths,
disables redirects and does not log bodies.

These API methods return the immediate database-operation response; they do not request deployment,
restart, asynchronous job polling, or a follow-up GET. No documented idempotency guarantee is asserted:
although assigning an existing association uses nonduplicating upstream behavior, the SDK performs
no automatic retry. Repeated removal can return 404. A timeout or decoding failure does not establish
that a preceding write was rolled back. Calls share immutable operation state and the client's
thread-safe transport; callers must not mutate a supplied batch while the invocation snapshots it.

## Usage

```java
var tags = client.applications().tags();
var assignedTags = tags.list("application-uuid");
var afterSingleAssignment = tags.assign("application-uuid", "production");
var afterBatchAssignment = tags.assignAll("application-uuid", List.of("backend", "eu"));
var removal = tags.remove("application-uuid", "tag-uuid");
```

The example assumes an existing configured client and `java.util.List`. Tokens belong in secure
configuration, not source code. Removal affects an association on the actual server and should only
be used against an authorized environment.
