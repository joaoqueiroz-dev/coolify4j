# Deployment logs and timestamps

Inspected on 2026-12-10 at upstream commit
[`1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb`](https://github.com/coollabsio/coolify/tree/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb).
This is a source reference, not a tested Coolify release. These model additions are available since `0.1.0-alpha.3`.
See the [validation matrix](supported-endpoints.md#validation-matrix) for the maintainer's local test report and its limits.

## Contract references

- [Deployment controller](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Controllers/Api/DeployController.php),
  [deployment model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/ApplicationDeploymentQueue.php),
  [routes](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/routes/api.php),
  [OpenAPI](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/openapi.json),
  [sensitive-access helpers](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/bootstrap/helpers/api.php).
- [Deployment job](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Jobs/ApplicationDeploymentJob.php),
  especially `startDeployPhase()` and its finalization block.
- Official [active deployments](https://coolify.io/docs/api/endpoints/deployments/list-deployments),
  [lookup](https://coolify.io/docs/api/endpoints/deployments/get-deployment-by-uuid),
  [application history](https://coolify.io/docs/api/endpoints/deployments/list-deployments-by-app-uuid)
  and [permissions](https://coolify.io/docs/api/permissions).

## Existing endpoint inventory

No endpoint or transport extension is added. The existing `Deployment` model now exposes verified observability fields
through the same reads. Paths are relative to `/api/v1`; all requests use the configured complete Bearer token and
Accept application/json without a body.

| SDK operation | Method and path | Permission | Success |
|---|---|---|---|
| `deployments().list()` | GET /deployments | read; sensitive access for logs | 200 array of active/queued executions |
| `deployments().get(uuid)` | GET /deployments/{uuid} | read; sensitive access for logs | 200 deployment object |
| `deployments().listForApplication(uuid, skip, take)` | GET /deployments/applications/{uuid} | read; sensitive access for logs | 200 object with count and deployments array |

Token-team/resource restrictions still apply. Active listing filters queued/in-progress records; it is not a full
history endpoint. Lookup checks that the associated application belongs to the token team. Application history applies
application view policy and retains existing explicit skip/take pagination (defaults 0/10). There is no automatic page
traversal, permission preflight or fallback request.

## Added fields

All fields are optional strings. Missing and explicit-null values remain null; the SDK does not replace them with
empty logs, current timestamps or fabricated duration values. Present strings, including empty strings, timestamp offsets,
fractional precision and unfamiliar formats, are retained unchanged.

| Getter | Wire field | Meaning |
|---|---|---|
| `logs()` | logs | sensitive upstream log string, normally an encoded JSON array of entries |
| `createdAt()` | created_at | creation timestamp of the queued deployment record |
| `updatedAt()` | updated_at | record-update timestamp, not an execution-finish timestamp |
| `deployStartedAt()` | deploy_started_at | start of the phase that changes containers, not the start of the whole job/build |
| `finishedAt()` | finished_at | upstream finish timestamp, which may be absent while work is pending/running |

The generated OpenAPI includes logs/created_at/updated_at but omits deploy_started_at and finished_at. The pinned model
defines both extra timestamps with datetime casts and does not hide them. The deployment job sets deploy_started_at
conditionally when entering `startDeployPhase()`, and attempts to set finished_at in its finalization block. The model
also fills an absent finished_at when a saved status becomes final. These values do not establish total build duration
or completion of every cleanup action. Consumers may interpret disclosed timestamps according to that server version's
semantics; subtracting updated_at from created_at is not a reliable execution duration. No `duration()` is invented.

### Sensitive logs

The controller exposes logs only when `canReadResourceSecretsFromApi(application)` permits it. Ordinary read access can
still retrieve metadata/timestamps while logs are omitted. The helper considers sensitive token abilities and resource
policies; the SDK neither bypasses these checks nor treats a hidden log as an empty successful result.

The wire `logs` field is a string, not a JSON array. The model normally stores a JSON-encoded entry array, with fields
such as output, command, type and timestamp. `logs()` returns that string exactly: it does not parse the inner JSON,
remove ANSI sequences, normalize newlines, resolve secrets or convert entry schemas. An unfamiliar or malformed inner
log string therefore remains available as a string. An actual array/object/numeric/boolean wire value is incompatible
and fails with the common safe serialization exception.

The server may already redact individual entries. Disclosed logs can nevertheless contain sensitive output or commands;
callers must deliberately handle the getter. `Deployment.toString()` retains the existing redacted representation, and
`DeploymentHistory.toString()` also remains redacted. Configuration snapshots/diffs and nested application/server objects
are still not mapped. In-memory strings cannot be securely erased by this immutable API.

Each read is a snapshot, not a stream or subscription. Consumers choose any refresh policy themselves. The SDK performs
no polling or retries and does not claim real-time/exactly-once log delivery or stronger idempotency guarantees.

## Compatibility and verification

The original six-argument `Deployment(Long, String, String, String, Long, String)` constructor and its existing accessors
remain available, delegating the five new fields to null. The canonical record constructor now has eleven arguments;
record-component reflection and generated equality/hashCode include the new fields. A previously constructed metadata-only
record may therefore compare unequal to a response carrying logs/timestamps despite matching its original six fields.
This is a deliberate evolution of the pre-1.0 record, rather than a claim that every reflective/serialization use is
unchanged. SDK deserialization selects the canonical record constructor and preserves existing nullable metadata behavior.

Existing HTTP errors and validation rules remain in effect: documented/controller failures include 400/401/404, policy
or middleware can return 403/429, and unexpected statuses remain `CoolifyApiException` values. Malformed envelopes and
incompatible known fields remain safe `CoolifySerializationException` failures without retaining parser causes or input.
No response bodies, logs or timestamps are included in SDK exception text.

Local HTTPS tests cover the three reads with disclosed, omitted, explicit-null and empty observability fields; timestamp
and inner-log preservation; strict type decoding; authentication and existing history query behavior; redacted object
representations; one-request snapshots; and the retained constructor/record equality contract. These are mock contract
checks only. No running Coolify version has been tested or declared compatible.
