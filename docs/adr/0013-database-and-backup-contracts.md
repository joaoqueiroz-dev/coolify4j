# ADR 0013: Typed database creation and native backup operations

- Date: 2026-12-10
- Status: Proposed implementation policy within the approved Databases scope
- Decision owner: Maintainer

## Context

Boreal needs resource metadata, lifecycle controls and future creation/backup interfaces while consuming the published
SDK. The eight engine endpoints share placement/network/resource-limit fields but reject each other's credential keys.
Read payloads can contain secrets, hidden fields and nested server settings. Native backup support differs by engine,
and deletion can remove remote archives even when S3 deletion is disabled.

## Decision

Reuse the existing resource interface, immutable models, small internal implementation and shared ApiTransport.
Use one common creation builder with a sealed engine configuration implemented by eight immutable record/builders.
The configuration determines the fixed endpoint and internal payload mapping, avoiding public raw maps or incompatible
engine/key combinations. Keep response discriminators open strings and map only selected metadata and permitted URLs.

Creation defaults to private access without instant deployment; explicit public access requires a valid port.
Require explicit deletion options and disable conditional cleanup in the default stop operation. Redact all credential,
configuration, connection-URL and backup-output model/request/builder text representations.

Expose native schedules/history through databases().backups(). Use the existing PATCH backup_now contract for run,
not a guessed run endpoint. Preserve omitted versus explicit nullable fields in partial updates. Use explicit archive
deletion method names because the API cannot preserve reachable local files. Validate acknowledgements without inventing
execution IDs or claiming queued work has completed. Keep real-instance access and publication outside this work.

## Alternatives and consequences

- A single builder exposing every engine's fields permits invalid combinations and makes maintenance harder.
- Public generic maps expose protocol details and weaken validation/IDE completion; they remain internal only.
- Eight copies of transport/placement logic would drift as endpoints evolve; the shared request and transport avoid that.
- Implicit cleanup/instant-deploy defaults or permission preflight reads would create surprising effects and extra requests.

Adding an engine requires a deliberate configuration, fixed mapping, tests and inventory update. The public surface is
larger than a raw map, but each engine remains discoverable and isolated. The five supported native backup engines remain
server-authorized; capability hints do not establish runtime compatibility. Boreal can adopt these APIs only after a
separately approved SDK release or an explicitly local development installation.
