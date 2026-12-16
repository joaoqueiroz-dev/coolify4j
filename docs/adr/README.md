# Architecture decision records

Record significant architectural decisions here when they arise. Do not mark proposals as accepted before maintainer approval.

Use sequential names such as `0001-http-client-selection.md` and include:

- Title, date, status, and decision owner.
- Context and constraints.
- Proposed or accepted decision.
- Considered alternatives.
- Positive and negative consequences.
- Trade-offs and follow-up work.

Statuses: `Proposed`, `Accepted`, `Deprecated`, or `Superseded`. Link superseded records to their replacements and retain history.

- [0001: Minimum client configuration](0001-client-configuration.md) — Accepted for the builder contract and test dependencies; documented implementation policies remain revisable during review.
- [0002: Shared HTTP execution and resource contracts](0002-shared-http-resource-design.md) — Proposed implementation design within the approved HTTP/project-listing scope.
- [0003: Project write contracts](0003-project-write-contracts.md) — Proposed detailed request and acknowledgement design within the approved create/update/delete scope.
- [0004: Core server management contracts](0004-server-management-contracts.md) — Proposed field, acknowledgement, and deletion-option policies within the approved core server scope.

- [ADR 0005: Deployment contracts and partial outcomes](0005-deployment-contracts.md) — Proposed.

- [ADR 0006: Private-key management and sensitive material](0006-private-key-management.md) — Proposed.

- [ADR 0007: Core application management](0007-application-management.md) — Proposed.

- [ADR 0008: Application environment-variable operations](0008-application-environment-variables.md) — Proposed.

- [ADR 0009: Application storage and volume backups](0009-application-storage-and-backups.md) — Proposed.

- [ADR 0010: First-alpha packaging and publication](0010-first-release-publishing.md) — Proposed implementation policy.

- [ADR 0011: Versioned Javadoc from published artifacts](0011-versioned-javadoc-pages.md) — Proposed implementation policy.

- [ADR 0012: Team metadata and token-bound updates](0012-team-contracts.md) — Proposed implementation policy.

- [ADR 0013: Typed database creation and native backups](0013-database-and-backup-contracts.md) — Proposed implementation policy.

- [ADR 0014: Service creation and environment-variable contracts](0014-service-management-contracts.md) — Proposed implementation policy.

- [ADR 0015: Unified resource inventory metadata](0015-resource-inventory.md) — Proposed implementation policy.

- [ADR 0016: Runtime logs and deployment observability](0016-runtime-deployment-observability.md) — Proposed implementation policy.

- [ADR 0017: Structured HTTP error diagnostics](0017-http-error-diagnostics.md) — Proposed refinement of ADR 0002.

- [ADR 0018: Opt-in local Coolify validation lab](0018-local-coolify-validation.md) — Proposed local setup policy.
