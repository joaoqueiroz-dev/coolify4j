# Application and standalone database runtime logs

These operations target `0.1.0-alpha.3-SNAPSHOT` development and are absent from published `0.1.0-alpha.2`.
They read snapshots on demand; they do not stream, follow or poll. No real Coolify installation was contacted.

## References

Inspected on 2026-12-10 at upstream commit
[`1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb`](https://github.com/coollabsio/coolify/tree/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb).
This is a source reference, not a tested Coolify release.

- Official [application logs](https://coolify.io/docs/api/endpoints/applications/get-application-logs-by-uuid),
  [database logs](https://coolify.io/docs/api/endpoints/databases/get-database-logs-by-uuid) and
  [permissions](https://coolify.io/docs/api/permissions).
- [Application controller](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Controllers/Api/ApplicationsController.php),
  [database controller](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Controllers/Api/DatabasesController.php),
  [routes](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/routes/api.php) and
  [OpenAPI](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/openapi.json).
- [Docker helpers](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/bootstrap/helpers/docker.php)
  define line normalization, timestamp parsing, container lookup and log retrieval.
- [Variable model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/EnvironmentVariable.php)
  supplies server-side log redaction secrets.

## Endpoint inventory

| SDK operation | Method and path | Ability | Success |
|---|---|---|---|
| `applications().logs(uuid)` | GET /applications/{uuid}/logs | read:sensitive or root; application view policy | 200 object with required logs string |
| `applications().logs(uuid, options)` | same | same | same |
| `databases().logs(uuid)` | GET /databases/{uuid}/logs | read:sensitive or root | 200 object with required logs string |
| `databases().logs(uuid, options)` | same | same | same |

Paths are relative to `/api/v1`. Both calls use the configured complete Bearer token, Accept application/json and
no body or Content-Type. Ordinary `read` alone is insufficient. Membership, token-team/resource restrictions and
server-side authorization still apply; the SDK performs no permission preflight.

Both overloads without options explicitly send `lines=100&show_timestamps=false`. They do not silently request all logs.
The options overloads require a nonnull immutable options record and line selection.

| Option | Applications | Databases | SDK behavior |
|---|---|---|---|
| `lines` | yes | yes | `LogLines.last(0..10000)` or explicit `LogLines.all()` |
| `show_timestamps` | yes | yes | explicit boolean; false in defaults |
| `service_name` | yes | no | optional exact Compose service label, encoded as a query value |

`LogLines.last(0)` is valid in the pinned helper and requests no trailing lines. Counts outside 0..10000 fail locally
instead of relying on upstream fallback/clamping. `LogLines.all()` sends the documented `all` value. The server also
accepts legacy `-1`, but the SDK represents that intent through the named factory rather than an unchecked integer.

The pinned database source and OpenAPI support `all`, even when an older rendered documentation example shows only
an integer and default 100. No unverified service selector is sent for databases. Full-log responses may be large:
the shared transport buffers them in memory without an SDK response-size cap.

## Usage

```java
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationLogOptions;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseLogOptions;
import dev.joaoqueiroz.coolify4j.resource.log.LogLines;

// Both return immutable RuntimeLogs snapshots. Explicit logs() access may disclose sensitive text.
var applicationSnapshot = client.applications().logs("application-uuid");
var composeSnapshot = client.applications().logs("application-uuid",
    new ApplicationLogOptions(LogLines.last(200), true, "backend"));
var databaseSnapshot = client.databases().logs("database-uuid",
    new DatabaseLogOptions(LogLines.all(), true));
String sensitiveText = composeSnapshot.logs();
```

The application selector is a Compose service label, not a generated Docker container name. Null omits the parameter.
Supplied values remain unchanged; blank/control-containing selectors are rejected locally and other syntax rules
remain server-side. Identifiers use existing opaque-ID validation and are encoded as individual path segments.
Selectors are encoded independently, preserving spaces, slashes, Unicode, plus signs and query punctuation.

The pinned application controller searches existing containers. With a service selector it chooses the matching
`com.docker.compose.service` label or returns 404. Without one it prefers a running container and otherwise selects
the first available container. The source includes stopped containers, whereas the rendered endpoint description
speaks of matching running containers. The SDK records that discrepancy rather than enforcing a guessed state rule.

The database controller chooses the first returned database container. No containers returns 400, despite the
human-readable message saying the database is not running; that message is not parsed as an SDK state machine.
Underlying container lookup returns no containers for Swarm in the inspected helper, so Swarm runtime-log support is
not inferred from the lower-level Docker log command's separate service-log branch.

## Sensitive text and decoding

The pinned Docker helper removes ANSI colors, and the controllers sanitize/redact known secrets before returning logs.
The SDK does not add redaction, normalize line endings, decode timestamps, split lines or promise ANSI colors. Returned
text may still contain sensitive data that Coolify did not identify. `RuntimeLogs.toString()` and application options'
text representation redact content; explicit `logs()` and `serviceName()` accessors return supplied/server values.
No secure erasure of strings is promised.

A required string `logs` property follows the controller's success envelope. An empty string is valid. A missing/null
property, array/scalar root, wrong known-field type, malformed JSON or trailing content raises a safe
`CoolifySerializationException`, without retaining parser input/cause. Additive unknown fields are ignored.
The SDK never replaces failed or malformed responses with fabricated empty logs.

## Errors and execution behavior

Both calls are synchronous reads. Documented/controller errors include 400 invalid token/no containers, 401 authentication,
403 ability/policy denial and 404 missing resource or unmatched application service selector. Shared restrictions can
return 429, while remote failures can return 5xx. Any unexpected status, including redirects and unexpected 2xx, remains a
`CoolifyApiException`; response bodies/headers are not exposed. Transport deadlines/cancellation follow the existing
shared implementation, with safe causes retained for transport errors. No SDK retries are added.

These endpoints do not change lifecycle state or return a deployment/job handle. No automatic refresh, background polling,
streaming, cursor pagination, client-side caching or exactly-once/consistency guarantee is added. A consumer can request
a fresh snapshot explicitly according to its own scheduling and cancellation policy.

Local HTTPS behavioral tests cover both resources, exact wire defaults/options/authentication,  all/bounded lines,
query/path encoding, sensitive representations, malformed bodies, strict field types, HTTP errors, redirects and timeouts.
Mock tests and source review establish SDK behavior only; no running Coolify release is claimed compatible.

Preview and service-stack/sub-resource logs remain separate scopes. Publication and Boreal's Maven Central dependency
update require separate authorization; the already-published alpha remains unchanged.
