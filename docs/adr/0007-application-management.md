# ADR 0007: Core application management

- Status: Proposed
- Date: 2026-12-08

## Context

The maintainer approved list/get, all six creation origins, configuration update, delete, and start/stop/restart in one PR. The official controller shares a large set of configuration fields across origins and updates, with creation-only placement/source choices. Mutation responses include asynchronous acknowledgements and message-only skipped-deployment outcomes that OpenAPI does not fully describe.

## Proposed design

Use one Applications facade and the existing transport. CreateApplicationRequest combines explicit origin and placement with immutable ApplicationConfiguration. The same configuration supports partial updates through presence flags; internal payload mapping rejects creation-only fields on update. Outgoing build-pack, redirect, health-check and hash-algorithm choices use enums. Unknown read statuses/build packs remain strings. Snapshot lists and redact all configuration text representations. No public generic map or endpoint registry is added.

This avoids six near-duplicate large request builders and duplicated update fields, at the cost of runtime validation for origin-required fields and update eligibility. Separate sealed origin types would improve compile-time guarantees but substantially increase the initial public API. The selected design validates required fields locally and leaves server-specific rules authoritative.

Create normally expects 201 with UUID, but explicit instant deployment can produce 200 with only a message after a resource exists. Extend shared transport to retain status for this exact alternate envelope and validate required evidence according to status. Update accepts UUID or message-only acknowledgement. Start/restart UUIDs are execution references, not proof of a new deployment or completion.

Use explicit all-false deletion cleanup defaults and disable stop cleanup by default. These choices differ from upstream but match the existing server API's conservative option style. Deletion still changes records and queues work. Preserve explicit opt-in destructive flags.

## Consequences

The configuration contract is broad because the approved scope includes the full core configuration surface. New fields require deliberate typed additions and wire mapping; no arbitrary properties can bypass that review. Credentials and commands can still be sensitive through explicit accessors, and immutable strings cannot promise erasure. HTTP acknowledgements do not prove deployment, DNS, Compose loading or cleanup completion. No dependencies, SDK retry loop, polling, or actual infrastructure calls are introduced.

Environment-variable management, persistent storage, preview endpoints, tag management, destination management, clone, move, migration, rollback and logs remain separate scopes. Local HTTPS contracts do not establish compatibility with a running Coolify release.
