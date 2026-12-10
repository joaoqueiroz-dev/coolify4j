# Services and service environment variables

Inspected on 2026-12-10 at upstream commit
[`1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb`](https://github.com/coollabsio/coolify/tree/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb).
This is a source reference, not a tested Coolify release. These APIs target `0.1.0-alpha.3-SNAPSHOT` development and
are absent from published `0.1.0-alpha.2`. No real service, Docker host or secret was operated during development.

## References

- [Controller](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Controllers/Api/ServicesController.php),
  [routes](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/routes/api.php),
  [OpenAPI](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/openapi.json).
- [Service model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/Service.php),
  [service policy](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Policies/ServicePolicy.php),
  [variable model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/EnvironmentVariable.php),
  [API helpers](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/bootstrap/helpers/api.php).
- Official [list](https://coolify.io/docs/api/endpoints/services/list-services),
  [lookup](https://coolify.io/docs/api/endpoints/services/get-service-by-uuid),
  [creation](https://coolify.io/docs/api/endpoints/services/create-service),
  [start](https://coolify.io/docs/api/endpoints/services/start-service-by-uuid),
  [stop](https://coolify.io/docs/api/endpoints/services/stop-service-by-uuid),
  [restart](https://coolify.io/docs/api/endpoints/services/restart-service-by-uuid),
  [deletion](https://coolify.io/docs/api/endpoints/services/delete-service-by-uuid).
- Official variable [list](https://coolify.io/docs/api/endpoints/services/list-envs-by-service-uuid),
  [create](https://coolify.io/docs/api/endpoints/services/create-env-by-service-uuid),
  [update](https://coolify.io/docs/api/endpoints/services/update-env-by-service-uuid),
  [bulk upsert](https://coolify.io/docs/api/endpoints/services/update-envs-by-service-uuid),
  [delete](https://coolify.io/docs/api/endpoints/services/delete-env-by-service-uuid),
  [permissions](https://coolify.io/docs/api/permissions) and [errors](https://coolify.io/docs/api/errors).

## Endpoint inventory

All paths are relative to `/api/v1`. Requests use the configured complete Bearer token and Accept application/json.
Creation and variable POST/PATCH requests send JSON with Content-Type application/json. Lifecycle and deletion
requests are bodyless. These twelve method/path contracts use the existing shared transport without extensions.

| SDK operation | Method and path | Token ability | Success |
|---|---|---|---|
| `services().list()` | GET /services | read | 200 service array |
| `get(uuid)` | GET /services/{uuid} | read | 200 service metadata |
| `create(request)` | POST /services | write; deploy for instant deployment | 201 UUID and domains array |
| `start(uuid)` | POST /services/{uuid}/start | deploy | 200 queued-work message |
| `stop(uuid, options)` | POST /services/{uuid}/stop | deploy | 200 queued-work message |
| `restart(uuid, options)` | POST /services/{uuid}/restart | deploy | 200 queued-work message |
| `delete(uuid, options)` | DELETE /services/{uuid} | delete | 200 queued-deletion message |
| `environmentVariables().list(uuid)` | GET /services/{uuid}/envs | read | 200 variable array |
| `environmentVariables().create(uuid, request)` | POST /services/{uuid}/envs | write | 201 variable object with UUID |
| `environmentVariables().update(uuid, request)` | PATCH /services/{uuid}/envs | write | 201 variable object with UUID |
| `environmentVariables().upsertAll(uuid, requests)` | PATCH /services/{uuid}/envs/bulk | write | 201 nonempty variable array |
| `environmentVariables().delete(uuid, variable)` | DELETE /services/{uuid}/envs/{env_uuid} | delete | 200 message |

Token abilities are not sufficient on their own: membership, token team, resource access, creation and server placement
policies also apply. Lookup requires service view access. Lifecycle uses deploy/stop policy; deletion uses delete policy.
Every variable operation authorizes manageEnvironment (write access), including listing and deletion. Reading variable
values or Compose files additionally requires sensitive-read access; locked/inaccessible values can still be omitted.
The delete endpoint description mentions write/deploy, while its pinned route requires delete and the controller applies
the resource delete policy. The SDK follows the source and does not impose guessed permission preflights.

## Read contracts

`Service` exposes UUID, name, description, `service_type`, aggregate `status`, boolean `server_status`, environment/server/
destination IDs and destination type, network/label/log-redaction flags, optional raw/generated Compose text and unchanged
created/updated/deleted timestamp strings. Unknown status/type values are preserved. No enum normalization or fabricated
dates/health state is applied. Status aggregates stored container state and is not a real-time health probe.

The numeric service ID is hidden by the controller despite appearing in OpenAPI. Nested applications/databases and
destination/server/settings payloads are deliberately ignored until their contracts are approved. Container domains are
returned by creation; this SDK does not derive a domain list from nested lookup payloads. Missing top-level fields remain
null, including custom-Compose service type and permission-hidden Compose fields. Response Compose content is plain text,
whereas creation expects Base64. List results are immutable; no pagination or filters are documented for these operations.

Explicit Compose and variable getters can contain secrets. Requests, builders, read models and acknowledgements redact
their text representations. Strings remain in memory; secure erasure is not promised. Nested secret objects are not exposed.

## Creation

Choose exactly one fixed source factory:

```java
CreateServiceRequest.oneClick("n8n")
CreateServiceRequest.dockerCompose(base64Utf8Compose)
```

Factories return the common builder without setters for switching/combining sources. One-click types are open strings;
the installed server catalog determines availability and aliases. Invalid types return 404. Catalog discovery is outside
this scope. The SDK accepts already Base64-encoded Compose unchanged rather than encoding it twice or parsing YAML.
Upstream checks Base64/UTF-8, YAML/injection rules and the generated file with `docker compose config`; unreachable hosts
can cause the remote Compose acceptance check to be skipped. Validation is not proof that deployment will succeed.

Required placement: `projectUuid`, `serverUuid` and at least one of `environmentUuid`/`environmentName`. If both selectors
are supplied, the controller tries environment name first, then UUID, within the token-owned project. Multiple server
destinations require `destinationUuid`; the server checks association and whether the server can host resources.

| Builder field | JSON field | Behavior |
|---|---|---|
| source factory | type or docker_compose_raw | exactly one; immutable after factory selection |
| projectUuid / serverUuid | project_uuid / server_uuid | required opaque identifiers |
| environmentUuid / environmentName | environment_uuid / environment_name | at least one required |
| destinationUuid | destination_uuid | optional unless multiple destinations exist |
| name / description | name / description | optional; server validates/normalizes text |
| instantDeploy | instant_deploy | SDK explicitly sends false by default |
| connectToDockerNetwork | connect_to_docker_network | omitted unless supplied; some templates always connect |
| containerLabelEscapeEnabled | is_container_label_escape_enabled | omitted unless supplied; upstream default true |
| redactAllEnvValuesInLogs | redact_all_env_values_in_logs | omitted unless supplied; upstream default true; admin restricted |
| urls | urls | immutable list of ServiceContainerUrl(name, url); container/domain/conflict checks remain upstream |
| forceDomainOverride | force_domain_override | SDK explicitly sends false by default |
| tags | tags | immutable initial tag names; supplied names must contain at least two characters |

Optional null fields are omitted. Explicit false flags, empty description and empty URLs/tags arrays are preserved.
The SDK checks basic placement, nonblank supplied name/URL entries and name length; changing text/domain/template rules
remain server validations. It neither generates domains nor reads files. Invalid URL/Compose creation is rejected within
the upstream transaction; external deployment/DNS processing is not part of an SDK transaction.

Creation requires nonblank UUID and a domains array (which may be empty). Domain entries are unchanged server strings
and may themselves contain comma-separated URLs. No follow-up GET or additional permission is needed. An instant deployment
queues work after creation; the acknowledgement does not prove running state.

## Lifecycle and deletion

Start, stop and restart use POST, not their legacy GET routes. Start rejects a running service (400); stop rejects an
already stopped/exited service (400). Restart accepts `latest` to request fresh images. `stop(uuid)` sends
`docker_cleanup=false`, overriding upstream true; `restart(uuid)` sends `latest=false`. Explicit option records enable
either behavior. Cleanup depends on server disk thresholds and cooldown and is not an unconditional prune guarantee.

Deletion requires `DeleteServiceOptions`; there is no overload inheriting destructive server defaults. It always sends
`delete_configurations`, `delete_volumes`, `docker_cleanup`, `delete_connected_networks` and `delete_backups` as explicit
booleans. `defaults()` makes all five false. The record is still deleted and removal of Docker resources is queued.
It is not record-only deletion, a dry run, rollback protection or a guarantee that remote files survive. An unreachable
server may leave remote resources. The removed `delete_from_coolify_only` option is not exposed (upstream true returns 422).

Lifecycle and deletion require a nonblank message response (200). They acknowledge queued work, without returning a job
ID or waiting for completion. No exactly-once or idempotent-write guarantee is documented or asserted. An HTTP failure or
timeout after a write can leave its result uncertain; the SDK does not retry or orchestrate recovery.

## Environment variables

Use `services().environmentVariables()` with an explicit service UUID on every call. `ServiceEnvironmentVariableRequest`
supports only `key`, `value`, `comment`, `is_literal`, `is_multiline` and `is_shown_once`. Application preview/runtime/buildtime
flags are not sent. Keys are transmitted unchanged; upstream trims and normalizes them. Comments may contain at most
256 Unicode characters. Values are not trimmed, decoded, interpolated or resolved by the SDK.

Value and comment track presence independently: omission leaves existing data untouched on update; explicit null is sent
as JSON null; empty strings remain empty strings in the request. Omitted flags retain server defaults/existing values;
false is sent explicitly. Coolify may normalize input. A shown-once lock is permanent: setting false cannot unlock it,
though a replacement value can be written. Sensitive-read permission does not bypass locks or inaccessible shared references.

Create rejects duplicate keys (409). Unlike the minimal OpenAPI creation example, the pinned controller returns variable
metadata, so the SDK exposes the acknowledged object and requires its UUID. Update identifies an existing variable by key,
not UUID; an absent key returns 404. Neither method renames keys. Bulk upsert sends a nonempty `data` array, snapshots it
before serialization, and preserves order and duplicates. The server validates/saves each entry sequentially without an
enclosing transaction; earlier writes may persist on a later 422. There is no automatic rollback or retry.

Create/update and each bulk result require a nonblank UUID, while read metadata remains nullable. Delete addresses the
service-owned variable UUID and permanently deletes it, returning a message. No implicit restart/deploy is performed.
Upstream may generate or reference variables through service parsing, but SDK calls do not manage shared-variable scopes.

## Errors, verification and boundaries

Operations use common Coolify exceptions. Documented/controller failures include 400 invalid token/placement/state,
401 authentication, 403 policy/ability denial, 404 missing resources/templates/keys, 409 duplicate keys/domain conflicts
and 422 validation/Compose rejection. Shared middleware can return 429; remote failures can return 5xx. The received status
is preserved without exposing response bodies/headers. Unexpected success codes and redirects are also explicit HTTP errors.
Malformed JSON, wrong envelopes, incompatible known-field types or missing mutation acknowledgements fail safely as
serialization errors. Additive unknown fields are ignored. Opaque path IDs are validated locally and encoded once per
segment; no RFC UUID shape is imposed.

Local WireMock HTTPS tests cover both creation modes, exact methods/paths/authentication/statuses, explicit defaults,
cleanup choices, immutable collections, variable presence/flags/batches/redaction, strict response decoding, path encoding,
HTTP errors, redirects, write timeouts without extra SDK attempts and concurrent use. A standalone consumer checks public
contracts without calling Coolify. No real Coolify version has been tested or declared compatible.

General stack updates, nested application/database operations, template discovery, URLs after creation, logs, storage/
backups, post-creation tags, migration/clone and shared variables remain separate scopes. Publishing this work and updating
Boreal's Maven Central dependency require a separately authorized release; published alpha.2 remains unchanged.
