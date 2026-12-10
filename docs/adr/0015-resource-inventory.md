# ADR 0015: Unified resource inventory metadata

- Date: 2026-12-10
- Status: Proposed implementation policy within the approved inventory scope
- Decision owner: Maintainer

## Context

Boreal needs a consolidated tree of applications, service stacks and standalone databases. Coolify exposes GET /resources,
whose entries combine common fields with resource-specific payloads. Consumers should not need to request or retain
credentials, full configuration snapshots or new nested models merely to build an inventory.

## Decision

Expose `client.resources().list()` through a public resource contract, an immutable common metadata record and a small
internal implementation sharing ApiTransport. Preserve UUID, name, description, type, status, environment association and
created/updated timestamps. Keep types/statuses as open strings and dates unchanged rather than guessing future engine
sets, health states or timestamp formats. Missing metadata remains null; ignore additional resource-specific properties.

Return an immutable list and redact object text representations. No automatic caching, filtering, pagination traversal,
permission preflight or extra per-resource GET is introduced. Callers use existing resource contracts for actions and
further details. This delivery is independent of the concurrently approved runtime/deployment observability work.

## Alternatives and consequences

- Repeating three resource listings adds requests and consumer-side merging for the tree.
- A polymorphic union of complete application/database/service models couples the inventory to all resource contracts.
- Public arbitrary JSON/maps expose unstable protocol details and increase the risk of retaining secrets.

The small common record keeps inventory additions deliberate and compatible with the shared transport design. Real
Coolify compatibility and publication remain unverified/separately authorized; mocks test only the inspected contract.
