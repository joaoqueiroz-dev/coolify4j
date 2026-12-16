# Agent instructions

## Project and current scope

Coolify4j is an independent, community-maintained Java SDK for the Coolify REST API. It is not an official Coolify or coolLabs product.

- Current checkout coordinates: `dev.joaoqueiroz.coolify4j:coolify4j-sdk:0.1.0-alpha.4-SNAPSHOT`.
- Latest published alpha: `dev.joaoqueiroz.coolify4j:coolify4j-sdk:0.1.0-alpha.3` (2026-12-11).
- Base package: `dev.joaoqueiroz.coolify4j`.
- License: Apache License 2.0.

The repository is in early development. The parent POM aggregates only `coolify4j-sdk`. The SDK contains immutable client configuration, shared HTTP/JSON/query handling, core project/environment/server list/get/create/update/delete operations, deployment management, private-key management, core application management, application environment-variable management, application storage/backups, application previews, application tag associations, additional application destinations, and local tests. Java 17/21 CI and an opt-in release profile are configured. The first alpha, including parent POM, sources and Javadoc, is published on Maven Central. The standalone consumer under `build-tools/` is a build check, not a future SDK module. Add source directories with real source files rather than placeholder classes.

The maintainer authorized scaffolding, client configuration, Java HttpClient transport, Jackson, core project/environment/server list/get/create/update/delete operations and deployment management, explicit server deletion options, deployment listing/lookup/history/trigger/cancellation, private-key list/get/create/update/delete, core application list/get/create/update/delete/start/stop/restart across six origins, application environment-variable list/create/update/bulk-upsert/delete, application persistent/file storage CRUD and backup scheduling/run/schedule-and-archive deletion, application preview list/get/create-or-redeploy/domain-update/delete, application tag list/assign/remove-association, additional application destination list/add/remove-association, and local WireMock tests. Complete each agreed resource scope in a cohesive PR before moving to another. Server cloud provisioning, proxy maintenance, registries, migrations, shared variables, and nested resource models are separate scopes, not implicitly approved. Earlier discovery recommendations remain proposals. Confirm intended scope for further functionality. Do not create future integration modules without approval.

The maintainer authorized unified resource inventory through GET /resources, exposing immutable common metadata and
open resource/status types without nested resource models. This targets `0.1.0-alpha.3`; no automatic traversal,
filtering, caching, real-instance compatibility or publication is implied. Inventory and runtime/deployment observability
may be developed in parallel through separate issues and cohesive PRs, as explicitly approved by the maintainer.
The maintainer also authorized team listing/ID lookup, member listing by team ID, token-bound team/member lookup and
the authenticated team's build-server fallback update. These contracts are published since `0.1.0-alpha.3`.
Team image-scanning settings, general editing, invitations, membership/role
changes and team creation/deletion remain separate scopes.

The maintainer authorized standalone database list/get and creation for PostgreSQL, MySQL, MariaDB, MongoDB, Redis,
KeyDB, Dragonfly and ClickHouse, start/stop/restart, deletion with explicit cleanup options, and native backup schedule
list/create/update/immediate-run/history/schedule-and-execution deletion for supported engines. These APIs are in
published `0.1.0-alpha.3`; Boreal's dependency update requires its own development workflow.
Database update, SQLite creation, imports/restores, migration/clone, env vars, storage and
logs are separate scopes. Keep the agreed database delivery in one cohesive PR.

The maintainer authorized service list/get, one-click or Docker Compose creation, start/stop/restart, deletion with
explicit cleanup choices, and service environment-variable list/create/update/bulk-upsert/delete in one cohesive PR.
These APIs are published since `0.1.0-alpha.3`. General service updates, nested application/
database operations, template catalog discovery, storage/backups, tags after creation, logs, migration/clone and shared
variable management remain separate scopes. No plugin dependency update or publication is implicit in this work.

The maintainer additionally authorized application and standalone database runtime-log reads with verified query options,
and deployment logs plus created/updated/start/finish timestamps through existing deployment reads. These contracts target
`0.1.0-alpha.3` and may be developed in parallel with unified inventory using subagents and separate cohesive PRs.
Preserve the existing Deployment constructor while documenting added record components. No automatic refresh, log streaming,
shared-variable management, service runtime logs, IDE changes, real infrastructure access or publication is included.

The maintainer authorized preparation, promotion, tagging and Maven Central publication of `0.1.0-alpha.3`.
The immutable `v0.1.0-alpha.3` tag identifies main commit `985656619fd7853f6e1981f9909ee9798eced2e9`.
Release workflow 48829419216 passed protected signing/upload; the maintainer performed final Portal publication.
Public parent/SDK/source/Javadoc files match the signed bundle, and independent Java 17/21 consumers passed using
separate initially empty caches. The maintainer reports local real-instance testing on 2026-12-11; exact Coolify version
and operation evidence remain pending, so no version-specific compatibility is claimed. Further agent-run real-instance
tests require a dedicated authorized environment and explicit scope. This release authorization does not extend to future
releases, a GitHub Pages deployment, production infrastructure operations or a Boreal dependency change.

The maintainer authorized runtime HTTP error diagnostics. Development alpha.4 adds explicit apiMessage() and immutable
validationErrors() accessors to CoolifyApiException while preserving its status-only constructor and generic exception
text. Structured server text is untrusted and potentially sensitive: keep it out of logs, stack traces, telemetry and
Java serialization. Do not retain raw response bodies/headers or parser causes. Diagnostic decoding is best effort and
must not replace the original HTTP failure. See docs/api/errors.md and ADR 0017. No production calls, plugin edits or
new publication are included. The reported production server is Coolify v4.7.10; its database-creation 422 cause remains
unconfirmed, and this report does not establish version-specific runtime compatibility.

The maintainer authorized a local-only validation instance. The opt-in build-tools/local-coolify lab uses Docker Desktop's
desktop-linux context, loopback ports, generated ignored credentials, a dedicated SSH/Docker-in-Docker target and
process-scoped Java TLS trust. Do not mount the host Docker socket, reuse production credentials, modify global trust
or perform automatic destructive cleanup. Verified on 2026-12-16: Coolify v4.7.10 health and project/server/inventory list
reads over HTTPS with Java 17/21, using SDK commit fefc58bd20251f284b9a0d8644e9e67414074f4d. No database creation,
lifecycle, deletion or backup flow is claimed validated. Further real-operation testing requires explicit scope.

## Communication and decisions

- Communicate with the maintainer in Brazilian Portuguese.
- Write code, comments, Javadocs, errors, shared documentation, and commit messages in English.
- Explain meaningful decisions, alternatives, and trade-offs.
- Keep solutions incremental and proportional to actual needs.
- Obtain maintainer alignment for significant architectural changes and dependencies not already authorized.
- Record significant decisions in `docs/adr/`; unapproved decisions have status `Proposed`.
- Preserve user changes and avoid unrelated modifications.

## Git workflow

- `main` contains production code; `development` is the integration branch.
- Before changing tracked files for a new task, create a work branch from the latest `development` with a prefix matching the work: `feat/`, `bugfix/`, `docs/`, `refactor/`, or `chore/`. The maintainer's convention replaces the earlier `codex/` prefix.
- Commit and push task changes on the work branch and open its PR against `development` when authorized. Do not commit directly to `main` or `development`.
- Promotion from `development` to `main` uses a separate maintainer-approved PR. Do not merge PRs without authorization.

## Issue and board workflow

- Before implementing work, create or reuse its issue in `joaoqueiroz-dev/coolify4j` and add it to the [coolify4j Project](https://github.com/orgs/joaoqueiroz-dev/projects/11).
- Move the issue through the actual board statuses: `Backlog` for unscheduled proposals, `Ready` for approved work, `In progress` while implementing, `In review` when a reviewable PR is open, and `Done` after the delivery is merged and accepted.
- Reference the issue in the work branch's PR. Keep an issue open while review is pending; integration PRs target `development`, not the default `main` branch, so do not assume closing keywords will close it automatically.
- Report a blocked board update rather than claiming it succeeded. Do not change unrelated issues or project settings.

## Technical rules

- Prioritize long-term readability and maintenance. Follow `.editorconfig` and the Java conventions in `CONTRIBUTING.md` for production code and tests.
- Use four spaces, a 120-character line target, explicit imports, and braces for control-flow bodies. Put annotations on separate lines and expand method/constructor bodies; do not compress declarations, statements, or tests into single lines.
- Use descriptive names and whitespace to separate responsibilities. Reformat and optimize imports before submitting code; do not trade readability for fewer lines.

- Target Java 17. Use Maven and centralize shared configuration in the parent POM.
- Do not add Spring, Jakarta EE, Lombok, or application frameworks to the SDK.
- Java HttpClient handles transport and Jackson 3 handles JSON internally. JUnit Jupiter, AssertJ, and WireMock are test dependencies, with compiler and Surefire plugins. JaCoCo remains a candidate for later approved tasks.
- Prefer strongly typed, immutable models and documented public contracts.
- Centralize transport, URI encoding, authentication, serialization, and error handling when implemented.
- Add resources through public resource contracts/models and small internal implementations sharing `ApiTransport`; do not duplicate HTTP or JSON logic or expose Jackson types. See `docs/development/adding-resources.md`.
- Keep implementation details outside the supported public API. Use package-private visibility where practical.
- Design and verify thread safety rather than assuming it.
- Do not hide errors behind null, empty results, or success. Preserve causes safely when translating failures.

## API verification

Before implementing an operation, consult the [official API documentation](https://coolify.io/docs/api/overview) and [upstream source](https://github.com/coollabsio/coolify).

Record the version or commit and verify method, path, parameters, authentication, permissions, schemas, errors, asynchronous behavior, and documented idempotency guarantees.

Do not invent contracts or assume generated OpenAPI schemas are complete. Maintain an implemented-endpoint inventory and versions actually tested when implementation starts. Do not claim compatibility from documentation review alone.

## Security

- Never commit credentials or expose them in logs, exceptions, examples, or object representations.
- Avoid logging bodies that could contain secrets.
- Validate URLs, preserve TLS verification, and prevent redirects from leaking credentials.
- Enable real integration tests explicitly, using authorized isolated environments and dedicated tokens.
- Never perform destructive real infrastructure operations without explicit authorization.
- Do not add automatic retries for writes without sufficient guarantees and an approved policy.
- Do not publish artifacts, create releases, push tags, or deploy externally without explicit authorization.

## Verification and completion

Maven Central preparation, release metadata, sources/Javadoc packaging, GPG configuration, Java 17/21 CI, a standalone consumer check and a manual GitHub signing/upload workflow are authorized. Actual upload/publication, release/tag creation, secret/environment administration, DNS changes and real infrastructure operations require separate explicit authorization. Follow `docs/development/releases.md`; `central.skipUpload` defaults to true and `autoPublish` is false. Verification CI skips signing and has no publishing credentials. The manual release workflow uses a separately configured protected environment, validates main/version/tag, and uploads only when explicitly requested by the operator; final publication remains manual in the Portal.

Run `mvn clean verify` from the root when relevant. Configure Java and Maven, or use IntelliJ's bundled Maven. See `docs/development/intellij-idea.md`.

Add behavioral tests with functionality. Do not add artificial tests for an empty scaffold, disable checks to obtain a green build, or claim execution that did not occur.

Report changes, relevant decisions, checks actually run and results, and material limitations. Keep documentation consistent with actual repository capabilities.
