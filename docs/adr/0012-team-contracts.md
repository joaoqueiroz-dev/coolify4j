# ADR 0012: Team metadata and token-bound updates

- Date: 2026-12-10
- Status: Proposed implementation policy within the approved Teams scope
- Decision owner: Maintainer

## Context

Team reads are scoped to the API token, even where the generated documentation describes a list of all teams.
Team/member IDs are numeric and can be zero. The team response can contain credentials or unrelated settings, while
member responses hide the role/access pivot. PATCH /team exposes settings with effects on future infrastructure work.

## Decision

Use the established public resource interface/immutable model/internal implementation pattern with the shared
ApiTransport. Expose six approved operations through client.teams(), using canonical /team paths for token-bound reads
and update. Use nonnegative long request IDs and nullable metadata fields; do not invent unavailable roles or defaults.

Only the approved build-server fallback flag is writable through a required primitive boolean request. Return the
server's team metadata and require its ID and fallback flag as the write acknowledgement. Keep additional settings,
including the newer image-scanning flag, outside this delivery. All text representations redact model/request values.

## Alternatives and consequences

- Querying the user's other teams or switching token teams would contradict the inspected authorization model.
- A generic settings map or broad User model would expose unrelated/sensitive fields and weaken the public contract.
- Deprecated route aliases and automatic fallback could mask unsupported API versions and add requests.

The implementation stays small, stateless and consistent with existing resources. Callers must use a token for the
intended team with whole-team access and sufficient read/write permissions. IDs distinguish the root team from null.
The update may change future build placement but does not trigger a deployment. Response validation protects against
empty acknowledgements while preserving uncertain write outcomes. No real-instance compatibility is established.
