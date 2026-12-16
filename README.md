# Coolify4j

**The Java ecosystem for Coolify.**

Coolify4j is an independent, community-maintained Java SDK project for the Coolify REST API. Its goal is to provide a modern, type-safe, framework-independent integration for Java applications and infrastructure automation.

## Project status

The repository is in early development. The `coolify4j-sdk` module provides immutable client configuration, shared HTTP
transport, and core list/get/create/update/delete operations for projects, project-scoped environments, and servers,
plus deployment, SSH private-key and core application management including environment variables, storage/backups,
previews, tag associations, and additional destinations. It also includes team metadata, standalone databases/native
backups, service stacks/environment variables, unified inventory, runtime logs and deployment observability.
See [supported endpoints and contract references](docs/api/supported-endpoints.md).

- Latest published alpha: `0.1.0-alpha.3` (2026-12-11); see the [release notes](docs/releases/0.1.0-alpha.3.md).
- Current development version: `0.1.0-alpha.4-SNAPSHOT` (not published).
- Minimum target Java version: 17.
- The SDK and its parent POM, sources and Javadoc are available on Maven Central.
- Verified Coolify coverage is limited to the operations recorded in the
  [validation matrix](docs/api/supported-endpoints.md#validation-matrix).

An [optional local Coolify v4.7.10 lab](build-tools/local-coolify/README.md) now provides limited real-instance HTTPS
read validation on Java 17/21. See its recorded scope before assuming compatibility with other operations.

Further public API design, dependencies, and endpoint coverage require maintainer approval.

## Installation and Javadoc

```xml
<dependency>
    <groupId>dev.joaoqueiroz.coolify4j</groupId>
    <artifactId>coolify4j-sdk</artifactId>
    <version>0.1.0-alpha.3</version>
</dependency>
```

The alpha targets Java 17 and is available from Maven Central without an additional repository declaration.
The [Javadoc site](https://joaoqueiroz-dev.github.io/coolify4j/) is prepared for GitHub Pages; its initial activation and
deployment are pending. See the [Javadoc publishing guide](docs/development/javadoc-pages.md) for setup, local preview
and version retention. The published
[Javadoc JAR](https://repo.maven.apache.org/maven2/dev/joaoqueiroz/coolify4j/coolify4j-sdk/0.1.0-alpha.3/coolify4j-sdk-0.1.0-alpha.3-javadoc.jar)
can also be downloaded and extracted locally.

## Release preparation

The [Verify workflow](.github/workflows/verify.yml) checks Java 17 and 21, unsigned source/Javadoc artifacts, and a
[standalone Maven consumer](build-tools/consumer-smoke/README.md). It does not publish artifacts or contact Coolify.

The opt-in `release` Maven profile attaches sources and strict Javadocs, signs the parent POM and SDK artifacts,
and prepares a Central Portal bundle. Upload is disabled by default, and automatic publication is disabled.
The manual [release workflow](.github/workflows/release.yml) can sign on GitHub using protected environment secrets.
It checks an existing release tag against the dispatched main commit, reuses Java 17/21 verification, and either saves
a signed bundle or explicitly uploads for Portal validation. Final publication remains manual in Sonatype.
See the [release guide](docs/development/releases.md) for `joaoqueiroz.dev` DNS verification, signing, credentials,
isolated compatibility validation, and the separate maintainer-approved publication steps.

## Getting started

Use a JDK 17 or newer and Maven 3.9.x. IntelliJ IDEA users can use bundled Maven.

Open the root `pom.xml` as a Maven project. See the [IntelliJ IDEA setup guide](docs/development/intellij-idea.md) for configuration and the first build.

From a terminal with Java and Maven configured:

```shell
mvn clean verify
```

This runs configuration and local HTTPS tests and packages the SDK JAR. Tests generate a temporary localhost certificate using the JDK's `keytool`; no Coolify instance is contacted. There is no application entry point or server to start.

## Client configuration

```java
import dev.joaoqueiroz.coolify4j.CoolifyClient;
import java.time.Duration;

CoolifyClient client = CoolifyClient.builder()
    .baseUrl("https://coolify.example.com")
    .apiToken(System.getenv("COOLIFY_TOKEN"))
    .connectTimeout(Duration.ofSeconds(5))
    .requestTimeout(Duration.ofSeconds(30))
    .build();
```

Construction validates configuration locally and makes no network requests. It does not verify token validity or permissions. Supply the complete token without a Bearer prefix. Tokens are preserved exactly and must contain only non-whitespace printable ASCII characters.

The HTTPS instance URL may have no path, `/`, `/api/v1`, or `/api/v1/`; it is normalized to `/api/v1` without a trailing slash. Custom ports and IPv6 hosts are supported. HTTP, other paths (including reverse-proxy prefixes), credentials, query strings, and fragments are rejected. Invalid configuration throws `IllegalArgumentException` at `build()` without echoing its input.

Connection and request timeouts default to 5 and 30 seconds and must be positive. The client is immutable and can be shared between threads; its mutable builder cannot. Reusing a builder does not change existing clients. Client and builder text representations redact configuration. No public token getter is provided; credentials remain in memory for the lifetime of their holders and are not securely erased.

## List projects

```java
import dev.joaoqueiroz.coolify4j.resource.project.Project;
import java.util.List;

List<Project> projects = client.projects().list();
Project project = client.projects().get("project-identifier");
```

This performs an authenticated `GET /api/v1/projects`, requiring read permission. The result is immutable; fields may be null if omitted or explicitly null, and unknown fields are ignored. Identifiers are opaque strings. New resources follow the [resource implementation guide](docs/development/adding-resources.md).

`get(uuid)` performs `GET /api/v1/projects/{uuid}` and returns the same project metadata model. Nested environments and other additional fields are ignored. The identifier must be nonblank, cannot contain whitespace or control characters, and cannot be `.` or `..`; it is encoded as one path segment without requiring RFC 4122 UUID syntax. Invalid identifiers fail locally with `IllegalArgumentException`. A missing project produces `CoolifyApiException` with status 404, not a null result.

HTTP failures throw `CoolifyApiException` with `statusCode()`. Connection failures, timeouts, and interruptions throw
`CoolifyConnectionException`, preserving the transport cause and interrupt flag. Invalid JSON, incompatible field types,
and unexpected success-response shapes or content types throw `CoolifySerializationException`. Raw error bodies,
headers and parser causes are not retained. No SDK retries are performed; redirects are not followed and normal JDK TLS
verification remains enabled.

Development `0.1.0-alpha.4-SNAPSHOT` adds explicit `apiMessage()` and immutable `validationErrors()` accessors for
supported JSON error responses. The published alpha.3 exposes status only. Exception messages, stack traces and Java
serialization exclude remote details. The explicit accessors return untrusted text that may echo secrets; review it
before using it in a UI and keep it out of logs and telemetry. See [HTTP error diagnostics](docs/api/errors.md) for usage,
supported shapes and best-effort decoding limits.

## Manage projects

The following examples execute writes when used against a configured instance. Use an authorized isolated instance and the required token permissions.

```java
import dev.joaoqueiroz.coolify4j.resource.project.CreateProjectRequest;
import dev.joaoqueiroz.coolify4j.resource.project.CreateProjectResponse;
import dev.joaoqueiroz.coolify4j.resource.project.UpdateProjectRequest;
import dev.joaoqueiroz.coolify4j.resource.project.UpdateProjectResponse;
import dev.joaoqueiroz.coolify4j.resource.project.DeleteProjectResponse;

CreateProjectResponse created = client.projects()
    .create(new CreateProjectRequest("Example project", "Development infrastructure"));

UpdateProjectResponse updated = client.projects().update(created.uuid(),
    UpdateProjectRequest.builder().name("Renamed project").build());

// Omit name; explicitly clear description.
client.projects().update(created.uuid(),
    UpdateProjectRequest.builder().description(null).build());

// Delete only a project you intend to remove, without deployed resources.
DeleteProjectResponse deleted = client.projects().delete(created.uuid());
```

Create and update require `write`; delete requires `delete`. Creation returns only `uuid`, not a complete `Project`; the server also creates default settings and a production environment. Update returns `uuid`, `name`, and `description` with HTTP 201. Fields not set on its builder are omitted; explicitly setting a field to null sends JSON null. The inspected server allows nullable update fields, but name has additional normalization, so null name is not guaranteed to remain null remotely. An update must supply at least one field; its request is immutable and builder reuse does not change existing requests.

Create requires a nonblank name locally; a null creation description is omitted. Server-side length, character, normalization, and permission rules remain authoritative. The SDK does not duplicate all validation rules or trim supplied content.

Deletion is refused with HTTP 400 while the project contains resources. Successful deletion also removes environments, project settings, and shared project variables. The SDK does not remove deployed resources first or retry a failed write. A timeout, communication failure, or malformed acknowledgement can occur after a remote change; inspect server state before deciding whether to repeat an operation. The SDK does not promise exactly-once execution.

## Manage environments

Environment operations always require the parent project identifier. Reads require `read`, create/update require `write`, and delete requires `delete`.

```java
import dev.joaoqueiroz.coolify4j.resource.environment.Environment;
import dev.joaoqueiroz.coolify4j.resource.environment.CreateEnvironmentRequest;
import dev.joaoqueiroz.coolify4j.resource.environment.CreateEnvironmentResponse;
import dev.joaoqueiroz.coolify4j.resource.environment.UpdateEnvironmentRequest;

List<Environment> environments = client.environments().list("project-identifier");
Environment staging = client.environments().get("project-identifier", "staging");

// Writes require an authorized instance and appropriate permissions.
CreateEnvironmentResponse createdEnvironment = client.environments().create("project-identifier",
    new CreateEnvironmentRequest("Staging Blue"));

client.environments().update("project-identifier", createdEnvironment.uuid(),
    UpdateEnvironmentRequest.builder().description("Integration environment").build());

client.environments().update("project-identifier", createdEnvironment.uuid(),
    UpdateEnvironmentRequest.builder().description(null).build());

// Only delete an environment you intend to remove and which contains no resources.
client.environments().delete("project-identifier", createdEnvironment.uuid());
```

The environment model exposes `id`, `uuid`, `name`, and `description`; list responses omit description. Additional fields, dates, and nested application/database/service payloads are ignored. Create accepts only name and returns uuid (201); update returns uuid/name/description (200); delete returns a message (200). Duplicate names can produce HTTP 409. Omitted update fields are preserved, and explicit null is sent unchanged.

Names are looked up before UUIDs by the server. Spaces and reserved characters in a nonblank name are encoded as one path segment; the SDK does not normalize them. Server naming rules may lowercase/trim names and replace slashes, so use the returned UUID for subsequent operations. For the literal name `environments`, use its UUID for lookup because that name collides with the list route. Control characters and dot segments are rejected locally.

The server refuses deletion while resources exist (400); successful deletion also removes shared environment variables. No cleanup orchestration, retries, or real-instance validation is provided. As with project writes, a timeout or invalid response does not establish that the remote operation failed.

## Manage servers

Server endpoints are team-level: tokens limited to selected projects/resources may receive 403 even with read permission. The returned `Server` contains only id, uuid, name, description, ip, port, and user; nested settings, credentials, logs, and resource payloads are ignored.

```java
import dev.joaoqueiroz.coolify4j.resource.server.Server;
import dev.joaoqueiroz.coolify4j.resource.server.CreateServerRequest;
import dev.joaoqueiroz.coolify4j.resource.server.CreateServerResponse;
import dev.joaoqueiroz.coolify4j.resource.server.UpdateServerRequest;
import dev.joaoqueiroz.coolify4j.resource.server.DeleteServerOptions;
import dev.joaoqueiroz.coolify4j.resource.server.ServerRole;

List<Server> servers = client.servers().list();
Server server = client.servers().get("server-identifier");

// Registers an existing SSH server, not a new cloud-provider instance.
CreateServerResponse createdServer = client.servers().create(CreateServerRequest.builder()
    .ip("203.0.113.10")
    .privateKeyUuid("existing-team-key-identifier")
    .name("Development server")
    .serverRole(ServerRole.BOTH)
    .build());

client.servers().update(createdServer.uuid(), UpdateServerRequest.builder()
    .description("Updated description")
    .wildcardDomain(null)
    .build());

// A real deletion, not a dry run. Optional destructive flags are all false.
client.servers().delete(createdServer.uuid(), DeleteServerOptions.defaults());
```

Create requires an IP/hostname and the UUID of an existing team SSH key. Other create fields are optional; omitted defaults are decided by Coolify. Creation and update return only a UUID acknowledgement (201), not a complete Server or proof that validation finished. Name controls and invalid ports are rejected locally; server-specific hostname, name, user, role, key, timezone, and configuration rules remain authoritative. Use `serverRole` instead of deprecated `is_build_server`. `sshHostKey` is accepted during create only; without it, upstream uses trust on first use.

The update builder tracks each field independently: unset keys are omitted, null is sent explicitly, and false/zero are not mistaken for absence. Null handling is field-specific on the server: domain/public-IP fields can be cleared, advanced settings may ignore null or reject it, and a null key UUID does not guarantee that the SSH key is removed. No blanket clearing semantics are promised. See the [server contract inventory](docs/api/supported-endpoints.md#server-contract-reference) for field coverage.

`delete(uuid)` is equivalent to `delete(uuid, DeleteServerOptions.defaults())`. Every SDK deletion flag defaults to false and is sent explicitly: `force`, `delete_from_provider`, `remove_ssh_key`, and `remove_resources_from_server`. The last intentionally differs from upstream's true default. Explicit choices use `DeleteServerOptions.builder()`. Force may delete primary resources; provider deletion may destroy a cloud instance; key removal may modify authorized_keys; physical cleanup may stop/remove resources or additional application destinations. Even all-false deletion changes server records/links and can queue work; it is not non-destructive or a dry run.

Reads require read, registration/update require write, and deletion requires delete; force/provider deletion and proxy changes can additionally require deploy. Local-host, nonempty, transferred, or provider-linked servers have server-side restrictions. `instantValidate` can queue validation, changing proxy type can queue remote proxy work, and accepted deletion can queue cleanup/provider jobs. A successful HTTP response does not prove these jobs completed. Inspect remote state after a timeout before considering another write.

Cloud-provider provisioning endpoints, validation/reset-host-key endpoints, proxy maintenance, registries, migrations, and shared variables remain outside this core server delivery.

## Manage deployments

```java
import dev.joaoqueiroz.coolify4j.resource.deployment.Deployment;
import dev.joaoqueiroz.coolify4j.resource.deployment.DeploymentHistory;
import dev.joaoqueiroz.coolify4j.resource.deployment.TriggerDeploymentRequest;
import dev.joaoqueiroz.coolify4j.resource.deployment.TriggerDeploymentResponse;

List<Deployment> active = client.deployments().list();
Deployment execution = client.deployments().get("deployment-identifier");
DeploymentHistory history = client.deployments()
    .listForApplication("application-identifier", 0, 10);

// Writes require an authorized instance and deploy permission.
TriggerDeploymentResponse triggered = client.deployments().trigger("resource-identifier");
TriggerDeploymentResponse tagged = client.deployments().trigger(
    TriggerDeploymentRequest.builder().tag("staging").build());
client.deployments().cancel("deployment-identifier");
```

Reads require `read`. The active list contains queued/in-progress executions; application history returns a total `count` and an immutable page. Its default skip/take is 0/10; explicit skip must be nonnegative and take positive. Deployment metadata exposes id, deployment UUID, status, commit, server ID, and application ID. Unknown statuses remain strings; optional logs/timestamps are described under [deployment observability](docs/api/deployment-observability.md). Configuration snapshots remain ignored.

Trigger accepts exactly one selection: a UUID list or a tag list. Options include force (false by default), cancel-previous policy (NONE by default), positive pull-request ID for UUID previews, and an optional Docker tag requiring a preview. Commas within individual selectors are rejected because the API uses comma-separated selectors. Preview changes can additionally require `write` permission. Server validation remains authoritative.

HTTP 200 does not mean every selected resource was queued or finished. `triggered.deployments()` contains per-resource outcomes, some without deployment UUIDs; upstream can omit missing selections or return an existing execution. Tag responses normalize `details` into the same list while retaining unassociated messages separately in `messages()`. Inspect both; `hasDeploymentUuid()` indicates only that an identifier is present. Batches are not transactional, and even a 429 can follow earlier queued work. Cancellation acknowledges a request for a queued/in-progress execution; it does not guarantee all remote cleanup completed. No automatic retries, polling, or real-instance verification is provided.

## Manage SSH private keys

```java
import dev.joaoqueiroz.coolify4j.resource.privatekey.CreatePrivateKeyRequest;
import dev.joaoqueiroz.coolify4j.resource.privatekey.UpdatePrivateKeyRequest;

var keys = client.privateKeys().list();
var key = client.privateKeys().get("key-identifier");

// Writes require an authorized instance and appropriate team permissions.
var createdKey = client.privateKeys().create(new CreatePrivateKeyRequest(
    System.getenv("COOLIFY_SSH_PRIVATE_KEY"), "Development key", null));
client.privateKeys().update(createdKey.uuid(), UpdatePrivateKeyRequest.builder()
    .description("Development infrastructure").build());
// Delete only an unused key you intend to remove.
client.privateKeys().delete(createdKey.uuid());
```

Reads require `read`; private material can be absent unless sensitive access is allowed. Treat returned key content as a secret: models, requests, builders, and acknowledgements redact their text representations, but explicit getters still return in-memory strings without secure erasure. Do not log those values. Public metadata includes fingerprint, key type/size, weakness and Git-related flags; unknown key types remain strings. Dates and team IDs are not exposed.

Create requires nonblank private material, with optional name/description. Null optional values are omitted and leave defaults to Coolify. The SDK transmits material unchanged; the inspected creation endpoint accepts plain text or base64. That base64 conversion is not present in the update controller. Cryptographic validity, supported algorithms, duplicate fingerprints, and name rules remain server-side.

Updates track supplied fields: omission preserves the remote field and explicit null description is sent. Supplied name and private material must be nonblank. Replacing material may update server-side key files and refresh SSH connections; a UUID acknowledgement (201) does not prove those side effects completed. Create/update require `write` plus an authorized team role; delete requires `delete` plus that role. Deletion returns 422 while the key is referenced by servers, applications, storage, or Git integrations. The SDK does not detach references or rotate authorized_keys automatically. A timeout or malformed response after a write leaves its outcome uncertain; no SDK retry is performed.

## Manage applications

```java
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationConfiguration;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationSource;
import dev.joaoqueiroz.coolify4j.resource.application.CreateApplicationRequest;

var applications = client.applications().list();
var taggedApplications = client.applications().listByTag("staging");
var application = client.applications().get("application-identifier");

// Writes require an authorized instance and appropriate permissions.
var createdApplication = client.applications().create(
    CreateApplicationRequest.builder(ApplicationSource.DOCKER_IMAGE)
        .projectUuid("project-identifier")
        .serverUuid("server-identifier")
        .environmentUuid("environment-identifier")
        .configuration(ApplicationConfiguration.builder()
            .name("Example application")
            .dockerRegistryImageName("example/application")
            .dockerRegistryImageTag("stable")
            .portsExposes("8080")
            .build())
        .build());

client.applications().update("application-identifier", ApplicationConfiguration.builder()
    .description(null).isAutoDeployEnabled(false).build());
var started = client.applications().start("application-identifier");
client.applications().restart("application-identifier");
client.applications().stop("application-identifier");
// Deletes the application record and queues work; it is not a dry run.
client.applications().delete("application-identifier");
```

Creation supports `PUBLIC_GIT`, `GITHUB_APP`, `GITEA_APP`, `DEPLOY_KEY`, `DOCKERFILE`, and `DOCKER_IMAGE`. Supply project/server UUIDs and an environment name or UUID. Git origins require repository, branch, and build pack; private origins additionally require their source/key UUID. Dockerfile-only creation requires base64-encoded Dockerfile content; image creation requires an image name. Existing source credentials and destination selection remain server-validated. See the [application contract inventory](docs/api/supported-endpoints.md#application-contract-reference).

`ApplicationConfiguration` provides typed fields for source, build/runtime commands, domains, Compose routing, health checks, limits, authentication and application settings. Builders snapshot lists and distinguish omitted fields from explicit null, false, zero, and empty lists. Null clearing is field-specific upstream. Update rejects creation-only private-key selection, tags, automatic domain generation and raw Compose content; separate preview and tag endpoints are outside this delivery. Sensitive values are accessible only through explicitly supplied request accessors; all model/request text representations redact content. Read metadata intentionally ignores credentials, nested settings, logs, and configuration bodies.

Creation defaults `instant_deploy` to false. Normal creation returns UUID/domains (201), but an explicitly requested instant deployment can return only a message (200) after creation. Update returns UUID or a skipped-deployment message (200). A missing UUID on those alternate outcomes is preserved, not replaced with a fabricated identifier. Start/restart can return an existing deployment UUID when a request is skipped. Inspect the outcome; an acknowledgement never proves remote completion.

Reads require `read`, creation/update require `write`, deletion requires `delete`, and start/stop/restart require `deploy`. Instant deployment additionally requires deploy; server placement, team credentials, build servers and some configuration changes have further policies. SDK start defaults force/instant-deploy to false. Stop disables conditional Docker cleanup by default; explicit choices use `StartApplicationOptions` and `StopApplicationOptions`. `DeleteApplicationOptions.defaults()` explicitly disables configuration, volume, network, backup removal and Docker cleanup, overriding several upstream defaults. Application deletion and queued work still occur. There are no automatic retries, polling or real-instance compatibility claims.

## Runtime logs and deployment observability

Available since `0.1.0-alpha.3`.

```java
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationLogOptions;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseLogOptions;
import dev.joaoqueiroz.coolify4j.resource.log.LogLines;

// Requires read:sensitive or root plus the applicable resource access policy.
var applicationOutput = client.applications().logs("application-uuid",
    new ApplicationLogOptions(LogLines.last(200), true, "web"));
var databaseOutput = client.databases().logs("database-uuid",
    new DatabaseLogOptions(LogLines.last(200), true));

// Metadata requires read; logs can remain null when sensitive access is unavailable.
var deployment = client.deployments().get("deployment-uuid");
String rawBuildLogs = deployment.logs();
String queuedAt = deployment.createdAt();
String deployPhaseStartedAt = deployment.deployStartedAt();
String finishedAt = deployment.finishedAt();
```

No-options runtime queries explicitly request 100 lines without timestamps. `LogLines.all()` opts into a potentially
large response; the shared transport buffers it in memory. `serviceName` selects a Compose service only for application
logs. Coolify sanitizes runtime output and removes ANSI escapes; returned text is preserved, without promised colors.
Each call reads one snapshot and adds no automatic refresh. See [runtime log contracts](docs/api/runtime-logs.md).

Deployment logs retain the raw upstream string, normally JSON-encoded entries. Timestamp strings and missing/hidden values
are preserved. `deployStartedAt` marks the deploy phase, not total build start, and `updatedAt` is not a finish time.
The original six-argument Deployment constructor remains; record reflection/equality now includes the added fields.
See [deployment observability and compatibility](docs/api/deployment-observability.md).
## Manage application environment variables

```java
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.EnvironmentVariableRequest;

var variables = client.applications().environmentVariables();
var listedVariables = variables.list("application-identifier");

// Writes require an authorized instance and environment-management permissions.
var createdVariable = variables.create("application-identifier",
    EnvironmentVariableRequest.builder("API_TOKEN")
        .value(System.getenv("APPLICATION_API_TOKEN"))
        .runtime(true).buildtime(false)
        .build());

// Update uses key plus preview selection; omitting value preserves it.
variables.update("application-identifier", EnvironmentVariableRequest.builder("API_TOKEN")
    .preview(false).comment("Runtime token").build());

variables.upsertAll("application-identifier", List.of(
    EnvironmentVariableRequest.builder("LOG_LEVEL").value("info").build(),
    EnvironmentVariableRequest.builder("LOG_LEVEL").preview(true).value("debug").build()));

// Delete only the application-owned variable you intend to remove, by its UUID.
variables.delete("application-identifier", createdVariable.uuid());
```

The list includes regular and preview variables. Update identifies a variable by key and `preview` (false by default), while delete uses the variable UUID. Requests preserve key/value content unchanged; Coolify decides key normalization and validation. Creation may also create a preview copy server-side. Shared-variable endpoints and automatic deployment are not part of these operations.

Omitted value/comment differ from explicit null or empty text. Optional literal, multiline, shown-once, runtime and buildtime flags are omitted unless set; explicit false is preserved. When creating a variable, server defaults apply to omitted flags. On update/upsert of an existing variable, omitted values/flags are preserved. `shownOnce(true)` permanently locks value disclosure upstream; false cannot unlock it, although a replacement value can still be saved.

Values and resolved values may be absent because of token permissions, resource policy, locks or shared-reference restrictions. The SDK retains null and never reconstructs a hidden secret. Explicit getters can contain secrets; all variable/request/response text representations redact content, and in-memory strings are not securely erased. Reads require `read` (plus authorized sensitive access to disclose values), writes require `write`, and deletion requires `delete`; environment-management policy also applies. Bulk upsert is one ordered request and is not transactional: earlier items can persist before a later error. No automatic retries, redeployment, or running-instance compatibility guarantee is provided. See the [variable contract inventory](docs/api/supported-endpoints.md#application-environment-variable-contract-reference).

## Manage application storage and backups

```java
import dev.joaoqueiroz.coolify4j.resource.application.storage.CreatePersistentStorageRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageBackupScheduleRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageReference;
import dev.joaoqueiroz.coolify4j.resource.application.storage.UpdatePersistentStorageRequest;

var storages = client.applications().storages();
var storageLists = storages.list("application-identifier");

// Writes require an authorized instance and appropriate permissions.
var volume = storages.createPersistent("application-identifier",
    new CreatePersistentStorageRequest("data", "/data"));
storages.updatePersistent("application-identifier",
    UpdatePersistentStorageRequest.builder(StorageReference.byUuid("volume-identifier"))
        .previewSuffixEnabled(false).build());

storages.setBackupSchedule("application-identifier", "volume-identifier",
    StorageBackupScheduleRequest.builder("0 2 * * *")
        .enabled(true).stopDuringBackup(false).retentionAmountLocally(7).build());
var queuedBackup = storages.runBackup("application-identifier", "volume-identifier");
```

Storage listing returns separate immutable `persistentStorages()` and `fileStorages()` lists. Typed creation/update methods prevent mixing volume fields with file fields. File creation explicitly selects `FileMountMode.MANAGED_FILE`, `DIRECTORY`, or `HOST_FILE`; directories and host files require `fsPath`, and only managed files accept supplied content. Paths/content are transmitted unchanged. The SDK never accesses the caller's filesystem or SSH-connects itself. Updates select by `StorageReference.byUuid(...)` or positive numeric `byId(...)` in the PATCH body, and support only supplied fields. File content omission differs from explicit null/empty content. Compose/Git-managed storages may be read-only except for preview suffix changes.

Saving file content can initiate immediate or background remote writes. Reads may hide content or return binary/size placeholders. Treat paths/content and explicit accessors as sensitive; object text representations redact them. Creation/update acknowledgements are metadata, not proof of completed remote writes or mounted storage. File content and paths outside the resource directory can require additional deploy permission; detailed path, ownership and server-state rules remain upstream.

`setBackupSchedule` creates or replaces a volume/directory schedule. It is a PUT replacement: omitted enabled/retention/S3 options can reset to server defaults rather than preserve existing settings; timeout and notification omission follow the server's specific policy. Options cover cron/human frequency, local/S3 retention, destinations, timeout, notifications and stopping containers. `saveS3(true)` requires usable existing team S3 destinations; disabling local backups requires S3. `stopDuringBackup(true)` additionally requires deploy and can stop containers. Running a backup requires an existing schedule plus write/deploy permissions; the returned UUID identifies the schedule, not a completed archive.

`deleteBackupScheduleAndArchives(applicationUuid, storageUuid)` deliberately names the endpoint's destructive behavior: it removes the schedule **and local/S3 backup archives**. There is no preserve-archives option on that endpoint. Busy or recovering backups can cause 409. `delete(applicationUuid, storageUuid)` can remove managed files from the server and is blocked for read-only storage or storage with backup schedules. Outside host paths are protected upstream; the SDK does not automatically remove schedules to make deletion succeed. Persistent metadata deletion does not promise removal of the physical Docker volume. No retries, polling, restore, S3 provisioning or real-instance compatibility guarantees are provided. See the [storage contract inventory](docs/api/supported-endpoints.md#application-storage-and-backup-contract-reference).

## Manage application previews

See the [manage application previews contracts and usage](docs/api/application-previews.md) for the complete approved operations, source references, permissions and asynchronous effects. These operations share the existing client transport and do not perform completion polling or automatic retries.

## Manage application tags

See the [manage application tags contracts and usage](docs/api/application-tags.md) for the complete approved operations, source references, permissions and asynchronous effects. These operations share the existing client transport and do not perform completion polling or automatic retries.

## Manage additional application destinations

See the [manage additional application destinations contracts and usage](docs/api/application-destinations.md) for the complete approved operations, source references, permissions and asynchronous effects. These operations share the existing client transport and do not perform completion polling or automatic retries.

## Manage teams

```java
import dev.joaoqueiroz.coolify4j.resource.team.UpdateTeamRequest;

var teams = client.teams();
var visibleTeams = teams.list();
var tokenTeam = teams.current();
var members = teams.currentMembers();
var teamById = teams.get(tokenTeam.id());
var membersById = teams.members(tokenTeam.id());

// Requires write permission and team owner/admin access; changes future build placement.
var updatedTeam = teams.updateCurrent(new UpdateTeamRequest(false));
```

These operations are available since `0.1.0-alpha.3`.
Team IDs are numeric and include zero for the root team. Requests remain scoped to the token's team; listing does not
enumerate every team belonging to the user. Member email accessors can contain personal information; text
representations redact values, and membership roles are not inferred from hidden server fields.
See the [Teams contracts, permissions and limitations](docs/api/teams.md).

## Manage databases and native backups

These APIs are available since `0.1.0-alpha.3`.
Consumers such as Boreal can adopt this version through their own dependency-update workflow.

```java
import dev.joaoqueiroz.coolify4j.resource.database.CreateDatabaseRequest;
import dev.joaoqueiroz.coolify4j.resource.database.DeleteDatabaseOptions;
import dev.joaoqueiroz.coolify4j.resource.database.PostgresqlConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupRequest;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DeleteDatabaseBackupOptions;

var databases = client.databases();
var listed = databases.list();
var existing = databases.get("database-uuid");

// Requires write permission and authorized disposable infrastructure.
var created = databases.create(CreateDatabaseRequest.builder(PostgresqlConfiguration.builder()
        .user("catalog_owner").database("catalog").build())
    .projectUuid("project-uuid").environmentUuid("environment-uuid").serverUuid("server-uuid")
    .name("Catalog").build());
databases.start(created.uuid()); // Requires deploy; returns a queued-work acknowledgement.
databases.stop(created.uuid());
databases.restart(created.uuid());

var backups = databases.backups();
var schedule = backups.create(created.uuid(), DatabaseBackupRequest.builder().frequency("daily").build());
backups.run(created.uuid(), schedule.uuid()); // Requires write and deploy; does not wait for an archive.
var history = backups.executions(created.uuid(), schedule.uuid());

// Destructive: schedule/execution records and reachable local archives are removed; S3 copies stay.
backups.deleteScheduleAndArchives(created.uuid(), schedule.uuid(), new DeleteDatabaseBackupOptions(false));
// Deletes the database record and queues cleanup, with all optional cleanup flags explicitly false.
databases.delete(created.uuid(), DeleteDatabaseOptions.defaults());
```

Choose the corresponding typed configuration for MySQL, MariaDB, MongoDB, Redis, KeyDB, Dragonfly or ClickHouse.
Creation is private and does not trigger deployment by default. Status/type strings and environment associations are
preserved for consumer inventories. Connection URL getters may contain credentials and remain null when hidden by
permissions or locked values; text representations redact content. Native scheduled backups are available for the five
supported SQL/document engines, not Redis/KeyDB/Dragonfly. See the [database contract inventory](docs/api/databases.md)
for every endpoint, permission, configuration option and asynchronous/deletion limitation.

## Unified resource inventory

Available since `0.1.0-alpha.3`.

```java
var resources = client.resources().list();
for (var resource : resources) {
    String uuid = resource.uuid();
    String type = resource.type();
    String status = resource.status();
    Long environmentId = resource.environmentId();
}
```

One request returns common metadata for visible applications, services and standalone databases. The immutable model
preserves unknown types/statuses, environment associations and server timestamp strings, while ignoring resource-specific
and sensitive nested fields. Consumers can group results by environment and use the existing resource APIs for details
and actions. See [the inventory contract](docs/api/resources.md) for permissions, limitations and verified references.
## Manage services and environment variables

These APIs are available since `0.1.0-alpha.3`.
Boreal can adopt this published version through its own dependency-update workflow.

```java
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceRequest;
import dev.joaoqueiroz.coolify4j.resource.service.DeleteServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.ServiceContainerUrl;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariableRequest;

var services = client.services();
var stacks = services.list();
var stack = services.get("service-uuid");

// Requires write permission and authorized disposable infrastructure; no instant deployment by default.
var created = services.create(CreateServiceRequest.oneClick("n8n")
    .projectUuid("project-uuid").serverUuid("server-uuid").environmentName("production")
    .urls(List.of(new ServiceContainerUrl("n8n", "https://workflow.example.com"))).build());

// Alternative: supply a UTF-8 Compose file encoded exactly once.
String compose = "services:\n  redis:\n    image: redis:7\n";
var composeRequest = CreateServiceRequest.dockerCompose(Base64.getEncoder()
        .encodeToString(compose.getBytes(StandardCharsets.UTF_8)))
    .projectUuid("project-uuid").serverUuid("server-uuid").environmentUuid("environment-uuid").build();

services.start(created.uuid()); // Requires deploy; queue acknowledgement, not completion.
services.stop(created.uuid());  // Conditional Docker cleanup disabled.
services.restart(created.uuid()); // Latest-image pull disabled.

var variables = services.environmentVariables();
var currentVariables = variables.list(created.uuid());
var variable = variables.create(created.uuid(), ServiceEnvironmentVariableRequest.builder("EXAMPLE")
    .value("example-value").literal(true).build());
variables.update(created.uuid(), ServiceEnvironmentVariableRequest.builder("EXAMPLE").comment(null).build());
variables.upsertAll(created.uuid(), List.of(ServiceEnvironmentVariableRequest.builder("MODE").value("demo").build()));
variables.delete(created.uuid(), variable.uuid());

// Deletes the service record and queues removal; all optional cleanup flags are explicitly false.
services.delete(created.uuid(), DeleteServiceOptions.defaults());
```

One-click types remain open strings and are validated against the server's installed catalog. Compose and variable
getters can expose secrets when permitted; text representations redact them. Variable batches are not transactional,
and omitted fields differ from explicit null. See [Services contracts and limitations](docs/api/services.md).

## Repository layout

```text
coolify4j/
├── .github/pull_request_template.md
├── coolify4j-sdk/pom.xml
├── docs/
│   ├── adr/README.md
│   ├── architecture/README.md
│   └── development/intellij-idea.md
├── pom.xml
├── AGENTS.md
├── CHANGELOG.md
├── CONTRIBUTING.md
├── LICENSE
├── README.md
└── SECURITY.md
```

Only the SDK module exists. Spring Boot integrations, a Maven plugin, and a BOM are future possibilities, not current deliverables.

## Contributing and security

Read [CONTRIBUTING.md](CONTRIBUTING.md) before contributing and [AGENTS.md](AGENTS.md) when using coding agents. Report security concerns according to [SECURITY.md](SECURITY.md). See [CHANGELOG.md](CHANGELOG.md) for development changes.

## Official API references

- [Coolify API overview](https://coolify.io/docs/api/overview)
- [Coolify source repository](https://github.com/coollabsio/coolify)

## License and independence

Licensed under the [Apache License 2.0](LICENSE).

Coolify4j is an independent, community-maintained open-source project. It is not affiliated with, endorsed by, or an official product of Coolify or coolLabs.

The Coolify name is used to identify compatibility with the Coolify REST API. All third-party trademarks belong to their respective owners.
