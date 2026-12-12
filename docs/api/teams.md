# Teams: contracts and endpoint inventory

Inspected on 2026-12-10 at Coolify commit
[`1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb`](https://github.com/coollabsio/coolify/tree/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb).
This is an upstream source reference, not a tested Coolify release. SDK operations below are available since
`0.1.0-alpha.3`. See the [validation matrix](supported-endpoints.md#validation-matrix) for the maintainer's local test report.

## Official references

- [Controller](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Controllers/Api/TeamController.php),
  [routes](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/routes/api.php),
  [OpenAPI](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/openapi.json).
- [Team model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/Team.php),
  [User model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/User.php),
  [team policy](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Policies/TeamPolicy.php).
- [Ability/scope middleware](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Middleware/ApiAbility.php),
  [token membership middleware](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Middleware/EnsureTokenBelongsToCurrentTeamMember.php),
  [sensitive-access middleware](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Middleware/ApiSensitiveData.php).
- Official endpoint documentation: [list](https://coolify.io/docs/api/endpoints/teams/list-teams),
  [get](https://coolify.io/docs/api/endpoints/teams/get-team-by-id),
  [members by ID](https://coolify.io/docs/api/endpoints/teams/get-members-by-team-id),
  [token team](https://coolify.io/docs/api/endpoints/teams/get-token-team),
  [token members](https://coolify.io/docs/api/endpoints/teams/get-token-team-members),
  [update token team](https://coolify.io/docs/api/endpoints/teams/update-token-team).

## Implemented operations

All paths are relative to `/api/v1`. Requests use the complete Bearer token and `Accept: application/json`.
GET requests have no body or Content-Type. PATCH sends JSON with Content-Type `application/json`.

| SDK operation | Method and path | Permission | Request | Success |
|---|---|---|---|---|
| `teams().list()` | GET /teams | read | No parameters | 200 team array |
| `teams().get(id)` | GET /teams/{id} | read | Nonnegative numeric team ID | 200 team object |
| `teams().members(id)` | GET /teams/{id}/members | read | Nonnegative numeric team ID | 200 member array |
| `teams().current()` | GET /team | read | No parameters | 200 team object |
| `teams().currentMembers()` | GET /team/members | read | No parameters | 200 member array |
| `teams().updateCurrent(request)` | PATCH /team | write + team owner/admin | Explicit fallback boolean | 200 updated team object |

The API documentation describes GET /teams as listing all teams, but the inspected controller filters the user's teams
to the token's `team_id`. ID lookups reject a different team ID with 404 rather than switching the active team.
GET /team and GET /team/members use that same token-bound team directly. The SDK sends those canonical singular paths;
it does not call the deprecated `/teams/current` or `/teams/current/members` aliases or fall back after a 404.
No pagination or stronger consistency guarantee is documented for these reads.

IDs use `long` in requests and nullable `Long` in response metadata. Zero is valid for the instance-admin/root team and
root user; negative request IDs are rejected before HTTP execution. IDs are not opaque UUID strings. The server decides
whether any accepted ID is accessible. The SDK does not parse credentials to infer or cache a team ID.

The ability middleware treats teams as team-level routes: tokens or members restricted to selected projects,
environments or resources cannot use them. Membership, current creator access, API/IP restrictions and token abilities
remain server-enforced. TeamPolicy permits ID lookup/member reads for members of the team; updating requires an owner
or admin. The SDK does not relax these restrictions or perform a permission preflight.

## Models and sensitive fields

`Team` exposes `id`, `name`, `description`, `personalTeam` and `isBuildServerFallbackEnabled`. Nullable fields preserve
missing/redacted data without inventing defaults. Dates, notification credentials, nested members, custom server limits
and additional settings are not mapped. The schema advertises `custom_server_limit` and nested members, but the controller
hides the limit and does not explicitly load members for team metadata reads. Use the member operations instead.

`TeamMember` exposes only numeric `id`, `name` and `email`. The controller hides the membership `pivot`, including roles
and access grants; the SDK does not fabricate a role from a user field or infer one from the current token. Account
security fields, reset codes, password data, dates and unknown properties are ignored. Name/email accessors may contain
personal information; every model/request text representation is redacted. In-memory strings are not securely erased.

The shared decoder rejects coerced known fields, overflowing/fractional IDs, non-object list elements, wrong roots,
malformed JSON and trailing content. Unknown additive fields are ignored. Lists are immutable and empty only when an
empty array is actually returned; HTTP errors never become empty lists or null results.

## Build-server fallback update

`new UpdateTeamRequest(false)` explicitly disables fallback; true explicitly enables it. The SDK sends exactly
`is_build_server_fallback_enabled` in PATCH /team, without an ID, null, omitted/default flag or additional setting.
The controller permits this boolean alone and applies the validated fields. Other fields remain unchanged.

This flag permits builds to use their deployment server when no usable dedicated build server is available.
The inspected controller synchronously updates the team and returns its metadata; it does not enqueue a deployment or
trigger a build. The result is server-reported metadata, not a promise of where a concurrent/future build will execute.
The SDK requires a nonnegative response ID and a non-null fallback flag as the update acknowledgement, based on the
controller returning the persisted team. Read metadata remains nullable. No follow-up GET (and read permission) is needed.

The current endpoint also accepts `scan_images_on_new_servers`. Image scanning configuration is outside the approved
fallback-only scope and is not exposed or sent. General team editing, invitations, membership/role changes, shared team
variables and team creation/deletion are separate scopes.

## Errors, execution and validation limits

All operations expect exactly HTTP 200. Controller/OpenAPI errors include 400/401/403/404, with 422 for invalid updates;
shared middleware can also reject access or return 429/5xx. In particular, token-team reads and updates can return 404
even where the generated response list omits it. Every unexpected status is retained in `CoolifyApiException`.
Sensitive bodies and parser causes are not exposed in errors.

No operation adds automatic retries, alias fallback, polling or HTTP orchestration. GET and PATCH use the existing
shared transport and client timeouts. There is no documented idempotency key or exactly-once update guarantee.
A timeout, disconnect or invalid acknowledgement after PATCH leaves the remote outcome uncertain, even though this
specific payload sets an explicit boolean. Reconcile before repeating a write. TLS verification and redirect blocking
remain enabled. One immutable resource instance is shared per client; concurrent use is covered by local tests.

Contract validation uses WireMock over local HTTPS only. No real Coolify instance was contacted and no runtime
compatibility version is claimed. See the [validation matrix](supported-endpoints.md#validation-matrix).
