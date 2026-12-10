# Standalone databases and native backups

Inspected on 2026-12-10 at upstream commit
[`1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb`](https://github.com/coollabsio/coolify/tree/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb).
This is a source reference, not a tested Coolify release. These APIs are new in `0.1.0-alpha.3-SNAPSHOT` development
and are absent from published `0.1.0-alpha.2`. No database or real infrastructure was operated during development.

## References

- [Controller](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Http/Controllers/Api/DatabasesController.php),
  [OpenAPI](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/openapi.json),
  [routes](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/routes/api.php).
- [Database policy](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Policies/DatabasePolicy.php),
  [PostgreSQL model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/StandalonePostgresql.php),
  [backup schedule](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/ScheduledDatabaseBackup.php),
  [execution model](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/app/Models/ScheduledDatabaseBackupExecution.php),
  [API helpers](https://github.com/coollabsio/coolify/blob/1d26d4347b130c754e5bd2bb0e7f22ce5a54f9fb/bootstrap/helpers/api.php).
- Official [database endpoints](https://coolify.io/docs/api/endpoints/databases/list-databases),
  [creation](https://coolify.io/docs/api/endpoints/databases/create-database-postgresql),
  [backup creation](https://coolify.io/docs/api/endpoints/databases/create-database-backup),
  [backup update](https://coolify.io/docs/api/endpoints/databases/update-database-backup),
  [execution history](https://coolify.io/docs/api/endpoints/databases/list-backup-executions),
  [deletion](https://coolify.io/docs/api/endpoints/databases/delete-database-by-uuid),
  [backup behavior](https://coolify.io/docs/databases/backups) and [permissions](https://coolify.io/docs/api/permissions).

## Endpoint inventory

All paths below are relative to `/api/v1`. Authentication is the configured Bearer token, with Accept application/json.
POST/PATCH with payloads send JSON and Content-Type application/json; lifecycle requests and DELETE are bodyless.

| SDK operation | Method and path | Token ability | Success |
|---|---|---|---|
| `databases().list()` | GET /databases | read | 200 database array |
| `get(uuid)` | GET /databases/{uuid} | read | 200 database metadata |
| `create(request)` | POST /databases/postgresql | write; deploy for instant deployment | 201 UUID and permitted URLs |
| `create(request)` | POST /databases/mysql | same | 201 UUID and permitted URLs |
| `create(request)` | POST /databases/mariadb | same | 201 UUID and permitted URLs |
| `create(request)` | POST /databases/mongodb | same | 201 UUID and permitted URLs |
| `create(request)` | POST /databases/redis | same | 201 UUID and permitted URLs |
| `create(request)` | POST /databases/keydb | same | 201 UUID and permitted URLs |
| `create(request)` | POST /databases/dragonfly | same | 201 UUID and permitted URLs |
| `create(request)` | POST /databases/clickhouse | same | 201 UUID and permitted URLs |
| `start(uuid)` | POST /databases/{uuid}/start | deploy | 200 queued-work message |
| `stop(uuid, options)` | POST /databases/{uuid}/stop | deploy | 200 queued-work message |
| `restart(uuid)` | POST /databases/{uuid}/restart | deploy | 200 queued-work message |
| `delete(uuid, options)` | DELETE /databases/{uuid} | delete | 200 queued-deletion message |
| `backups().list(uuid)` | GET /databases/{uuid}/backups | read | 200 schedule array, including executions |
| `backups().create(uuid, request)` | POST /databases/{uuid}/backups | write; deploy for backup_now | 201 schedule UUID/message |
| `backups().update(uuid, schedule, request)` | PATCH /databases/{uuid}/backups/{schedule} | write; deploy for backup_now | 200 message |
| `backups().executions(uuid, schedule)` | GET /databases/{uuid}/backups/{schedule}/executions | read | 200 object containing executions array |
| `backups().deleteScheduleAndArchives(...)` | DELETE /databases/{uuid}/backups/{schedule} | delete | 200 message |
| `backups().deleteExecutionAndArchive(...)` | DELETE /databases/{uuid}/backups/{schedule}/executions/{execution} | delete | 200 message |

`backups().run(uuid, schedule)` is a convenience over the existing PATCH endpoint with exactly `backup_now=true`.
There is no invented native database `/backups/run` endpoint, preliminary GET or extra schedule creation.
The returned message is not an execution UUID or evidence of a completed archive.

Shared membership, token scope, API/IP restrictions and resource policies apply. Database creation checks the target
environment, resource-creation policy and permission to place resources on the server. Native backup creation authorizes
manageBackups; updates authorize database update; new S3 destinations require useTeamCredentials. Instance database
restrictions remain server-side. No SDK permission preflight or bypass is attempted.
The delete documentation mentions write/deploy, but the pinned route requires delete and the controller applies the
database delete policy. The SDK records this discrepancy instead of imposing a fabricated permission contract.

## Typed creation

`CreateDatabaseRequest.builder(configuration)` takes exactly one immutable, sealed engine configuration. It determines
the endpoint and allowed engine fields; callers cannot mix PostgreSQL keys into a Redis request. Shared placement,
name, description, image, public-port, resource-limit and creation-tag options are modeled on the common builder.

| Engine configuration | Supported engine-specific options | Native scheduled backups |
|---|---|---|
| `PostgresqlConfiguration` | user, password, database, initdbArgs, hostAuthMethod, configurationBase64 | Yes |
| `MysqlConfiguration` | rootPassword, user, password, database, configurationBase64 | Yes |
| `MariadbConfiguration` | rootPassword, user, password, database, configurationBase64 | Yes |
| `MongodbConfiguration` | rootUsername, rootPassword, database, configurationBase64 | Yes |
| `RedisConfiguration` | password, configurationBase64 | No |
| `KeydbConfiguration` | password, configurationBase64 | No |
| `DragonflyConfiguration` | password | No |
| `ClickhouseConfiguration` | adminUser, adminPassword | Yes |

Every engine configuration has a builder; omitted options remain null and are not sent. Values are not trimmed,
configuration files are not encoded automatically, and no SDK image/password/database defaults are guessed.
The configurationBase64 value must be valid base64-encoded UTF-8 where supported; the server validates its contents.
MongoDB password/database creation fields are present in the controller despite being absent from the generated
creation schema. The implementation follows the verified controller.

Project and server UUIDs plus at least one environment name/UUID are required. Coolify resolves a supplied environment
name before trying the UUID. Destination selection depends on the server's destinations; multiple destinations require
an explicit valid destination UUID. Build-only servers cannot host these resources. These lookups stay server-side.

SDK creation explicitly defaults `instant_deploy=false` and `is_public=false`. Enabling public access locally requires
an explicit port from 1024 through 65535, avoiding the server's silent downgrade to private access without a port.
Public-port timeout must be positive. Remaining image, credential, CPU, memory, name and tag rules remain server-owned.
Explicit false, zero resource limits, empty strings and empty tag lists are retained where supplied; null options are omitted.
Tags are snapshotted on build. Creation acknowledgement requires the UUID, not a fabricated full database model.

## Metadata and connection URLs

`Database` exposes UUID, name/description/image, `databaseType`, status, environment/destination association,
public port/access and reported `serverStatus`, plus optional internal/external connection URLs. The actual database
wire discriminator is `database_type` (for example `standalone-postgresql`), not an assumed `type` property.
Unknown type/status strings are preserved; missing values remain null. The controller hides the numeric database ID.
Nested servers/settings, credentials, configuration bodies and list-embedded backup details are ignored; use backups()
for native schedules/history. The reported server status is not an SDK network probe.

Connection URLs can contain credentials. Their availability depends on sensitive token/resource access and locked
credentials; null is preserved and no URL or password is reconstructed. All model, request and builder text output is
redacted. Explicit accessors can still return sensitive values; callers must not log them or place them in IDE telemetry.
The SDK provides HTTP contracts, not JDBC connections, database drivers, tunneling or IDE-specific integrations.

## Backup settings, history and deletion

The native workflow supports PostgreSQL, MySQL, MariaDB, MongoDB and ClickHouse among the eight requested engines.
`DatabaseEngine.supportsScheduledBackups()` describes that inspected capability; the server remains authoritative.
No SDK engine-preflight request is made. Unsupported creation is an explicit server error, not a fake success/empty result.

Create requires a nonblank frequency. Update transmits only supplied settings; a request must contain at least one field.
The builder distinguishes omitted database selection/primary S3 UUID from explicit null, and preserves false, zero and
empty destination arrays. Nullable-field defaults and normalization remain controller-defined. Other options include
enabled, dumpAll, backupNow, local/S3 retention counts/days/storage limits, timeout and missing-backup notification days.
Timeout is 60–36000 seconds; notification days are 0–365; retention counts/storage limits are nonnegative.

S3 UUID lists are immutable, distinct and use existing team storage resources. An explicitly selected primary must belong
to an explicitly selected list. Enabling S3 requires a supplied destination; disabling local archives requires active S3.
On updates, omitted S3 state can come from the existing schedule. A supplied destination list replaces destinations;
the legacy primary-only update can retain other existing destinations according to the controller. This is not a generic
merge operation. No storage credentials are included in SDK metadata.

Create/update with backupNow=true queues DatabaseBackupJob and additionally requires deploy permission. Schedule
creation returns its UUID/message; update/run return a message. `executions()` requires the actual executions array
and never substitutes a missing array with an empty list. Lists, nested execution lists and S3 UUID lists are immutable.
Dates and status strings retain the server's representation. Filenames and diagnostic messages can contain sensitive
text even after server-side sanitization, so SDK text output redacts them.

Database deletion requires explicit `DeleteDatabaseOptions`: configurations, volumes, conditional Docker cleanup,
connected networks and database/storage backup archives. The SDK sends every flag, including false, rather than inheriting
upstream destructive defaults. All-false options still delete the database record and queue DeleteResourceJob.
Stop defaults to explicit `docker_cleanup=false` and accepts an explicit alternative. Start/restart can return 409 for an
operation already in progress, or 400/422 for resource state/prerequisite failures; acknowledgements are not readiness.

Deleting a backup schedule removes its execution records and attempts local archive deletion when the server is
functional. Deleting one execution similarly attempts its local file deletion. `delete_s3` explicitly controls S3 copies,
not local cleanup. There is no preserve-local-archives flag. An unreachable server can leave local files behind; remote
storage changes cannot be rolled back by a database transaction. Method names include Archives/Archive to make this
behavior visible. Do not equate an error with zero effects or an acknowledgement with completed cleanup.

## Validation and scope

HTTP errors include 400/401/403/404/409/422/429/5xx. Wrong success statuses, malformed JSON, wrong roots, coerced known
fields, overflowing/fractional numeric IDs and missing write acknowledgements fail explicitly. Shared transport preserves
safe network causes and removes parser/body values from diagnostics. TLS validation and redirect blocking remain enabled.
No SDK retries or automatic polling are added. A timeout or invalid response after a write leaves its remote outcome uncertain.

Local WireMock HTTPS tests exercise contracts and input/model behavior; the Java 17/21 build and standalone consumer
check packaging without a Coolify instance. Runtime compatibility is unverified. Database update, SQLite creation,
imports/restores, migrations, cloning, environment-variable/storage APIs and runtime logs are outside this delivery.

## Boreal adoption

Boreal currently resolves published `0.1.0-alpha.2` from Maven Central. This PR does not change that plugin dependency or
publish a new artifact. After review, integration and a separately approved SDK release, update the plugin to the newly
published version and verify it against its target Coolify version. Development compilation can use a local snapshot
installation, but that is not a Maven Central publication or evidence of real-instance compatibility. See the
[release guide](../development/releases.md) and [compatibility matrix](supported-endpoints.md#validation-matrix).
