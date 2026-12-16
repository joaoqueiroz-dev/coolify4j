# Changelog

Notable changes will be documented here. SDK versions are independent of Coolify versions. The project intends to follow Semantic Versioning; the pre-1.0 public API may change between releases.

## Unreleased

### Added

- An opt-in, isolated Docker Desktop Coolify v4.7.10 lab with local HTTPS, a dedicated SSH/Docker target, ignored runtime
  credentials and a loopback-restricted standalone SDK read check. Ordinary verification remains offline.

- Explicit `CoolifyApiException.apiMessage()` and immutable `validationErrors()` for structured HTTP error diagnostics,
  shared by every resource and HTTP verb. Retained diagnostics may be sensitive; exception text and Java serialization
  exclude them. Non-JSON, malformed or oversized error responses preserve the HTTP failure without parser causes.

### Changed

- Started `0.1.0-alpha.4-SNAPSHOT` development with matching parent/SDK/consumer versions and SCM `HEAD`, preserving
  published alpha.3 coordinates and the immutable release tag.

## 0.1.0-alpha.3 — 2026-12-11

Published on Maven Central with parent/SDK POMs, main/source/Javadoc JARs and signatures. Independent consumers passed
on Java 17 and 21 using separate initially empty Maven caches; all 30 public files match the signed CI bundle.
The maintainer reports local real-instance testing; version and operation evidence remain pending. See the
[release notes](docs/releases/0.1.0-alpha.3.md).

### Added

- Service list/lookup, one-click and Docker Compose creation, lifecycle controls and deletion with explicit cleanup
  options, plus service environment-variable creation, key-based updates, bulk upserts and UUID deletion.
- Immutable service contracts, presence-aware variable requests, sensitive-data redaction and local HTTPS tests.

- Application and standalone database runtime-log reads with typed line selectors, timestamp options and application
  service-name selection; immutable sensitive responses reuse the existing transport.
- Deployment raw log snapshots and created/updated/start/finish timestamps, preserving the existing constructor and
  secret-safe text representation. Record reflection/equality now includes the additional components.
- Standalone database queries and typed creation for PostgreSQL, MySQL, MariaDB, MongoDB, Redis, KeyDB, Dragonfly
  and ClickHouse; lifecycle management and deletion with explicit cleanup choices.
- Native database backup schedules, immediate runs, execution history and explicit archive deletion choices,
  with immutable metadata, secret-safe text representations and local HTTPS contract tests.

- Unified resource inventory through `client.resources().list()`, with immutable common metadata, open resource types,
  environment associations and timestamps for application/service/database trees.
- Team listing and ID/token-team lookup, member listing and authenticated-team build fallback updates,
  with immutable typed contracts, shared transport and local HTTPS tests.

- Manual versioned Javadoc publication preparation for GitHub Pages, using verified Maven Central artifacts,
  a retained version inventory, a documentation index and read-only CI checks.

### Changed

- Prepared the `0.1.0-alpha.3` candidate with matching parent/SDK/consumer versions and SCM tag `v0.1.0-alpha.3`.
- Retained the original six-argument `Deployment` constructor; record reflection, equality and hashing now include
  logs and four timestamp components. This can affect consumers comparing or reflecting deployment records.

- Started `0.1.0-alpha.3-SNAPSHOT` development with SCM `HEAD`, retaining published installation and Javadoc versions.
- Made release-guard fixtures independent of the current development version and required an explicit release-workflow version.
- Updated release and security documentation to record the first published alpha and distinguish it from development builds.

## 0.1.0-alpha.2 — 2026-12-09

First experimental release on Maven Central, including the parent POM, SDK JAR, sources, Javadoc and signatures.
Consumption was verified on Java 17 and 21 using empty Maven caches. No real Coolify compatibility is claimed.

### Changed

- Prepared `0.1.0-alpha.2` while preserving the unpublished `v0.1.0-alpha.1` tag.

- Completed Javadoc summaries for strict Java 17/21 release documentation, using standard inline return descriptions where appropriate.

- Standardized Java formatting across SDK sources and tests, with explicit imports, expanded blocks and shared EditorConfig rules for long-term readability.

### Fixed

- Separated HTTPS preparation from the 500 ms mutation deadline in write-timeout tests, retaining timeout causes and single-request assertions. Added a deliberately slower preparation response to reproduce the former failure reliably.

### Added

- Manual GitHub Actions release signing with protected environment secrets, main/version/tag guards, reusable verification and optional upload for Portal validation.

- First-alpha publication preparation with Central metadata, opt-in source/Javadoc artifacts, GPG signing and local-only bundle generation by default.
- Java 17/21 verification workflow and a standalone Maven consumer check, without publication credentials or real Coolify calls.
- Release and domain-verification guidance for `joaoqueiroz.dev`.

- Additional application destination listing, attachment and detachment with typed immutable contracts and local HTTPS tests.

- Application tag listing, assignment and association removal with typed immutable contracts and local HTTPS tests.

- Application preview listing, lookup, creation/redeployment, domain replacement and deletion with typed immutable contracts and local HTTPS tests.

- Application storage listing and typed persistent/file creation and updates, with explicit directory/host-file modes and UUID/ID selectors.
- Volume/directory backup scheduling, queued backup requests and explicit schedule-and-archive deletion, with local HTTPS tests.

- Application environment-variable listing, creation, key/preview update, bulk upsert and UUID deletion with typed sensitive contracts.
- Presence-aware value/comment updates, build/runtime/preview flags and local HTTPS behavioral tests.

- Core application management across six creation origins, typed configuration, metadata, updates, deletion and start/stop/restart acknowledgements.
- Explicit application cleanup choices, alternate creation outcomes, and local HTTPS behavioral tests.

- Private-key list/get/create/update/delete with typed immutable contracts, redacted representations, and local HTTPS tests.

- Deployment listing, lookup, paginated application history, triggering, and cancellation with immutable contracts.
- Separate handling of UUID/tag trigger envelopes and partial outcomes, plus local HTTPS contract tests.

- Core server management with typed create/update builders, request enums, metadata, and operation acknowledgements.
- Explicit conservative server deletion options and shared RFC-style query component encoding.
- Complete project-scoped environment management with typed metadata, requests, and acknowledgements.
- Endpoint-specific PATCH success statuses and shared local HTTPS test fixtures.
- Project creation, partial update, and deletion with typed immutable requests and operation-specific acknowledgements.
- JSON request encoding, per-operation expected status handling, and local HTTPS write-contract tests without SDK retries.
- Project lookup by opaque UUID with local identifier validation and shared JSON object decoding.
- Shared Java HttpClient transport, safe HTTP exceptions, Jackson decoding, and typed project listing.
- Local HTTPS contract tests, an endpoint inventory, and a guide for adding resources.
- Issue tracking through the coolify4j board and work-specific branch prefixes.
- Documented the `main`, `development`, and work-branch pull request workflow.
- Maven parent and SDK module targeting Java 17.
- Immutable `CoolifyClient` configuration and nested builder with HTTPS URL normalization, token validation, positive timeouts, and redacted text representations.
- Configuration tests using JUnit Jupiter and AssertJ, executed by Maven Surefire.
- Project overview, contribution guidance, security policy, and agent instructions.
- Apache License 2.0.
- IntelliJ IDEA setup guide and architecture documentation entry points.
- Editor, Git, and pull request conventions.
