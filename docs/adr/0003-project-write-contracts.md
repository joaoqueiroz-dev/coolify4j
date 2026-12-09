# ADR 0003: Project write contracts

- Status: Proposed
- Date: 2026-12-07
- Decision owner: project maintainer
- Scope: the maintainer approved completing project creation, update, and deletion in one PR. This record proposes the detailed public model design for review.

## Context

Project writes share request execution with existing reads but differ in HTTP success status and response shape. Updates distinguish absent keys from explicit null. Public contracts must remain independent of Jackson and avoid fabricated full-resource results.

## Proposed decision

Use CreateProjectRequest as an immutable record with required nonblank name and optional description. Omit a null creation description. Delegate version-dependent length/character validation and normalization to the server.

Use a dedicated immutable UpdateProjectRequest and nested builder. Track name/description presence separately from nullable values. An unset field is omitted; a set null is serialized as JSON null. Reject updates with no supplied fields locally. Do not implement a general-purpose tri-state framework for two fields. Do not claim null name remains null remotely: the inspected server sanitizes it separately from description.

Use separate CreateProjectResponse (uuid), UpdateProjectResponse (uuid/name/description), and DeleteProjectResponse (message) records. Require a nonblank uuid or message acknowledgement based on controller success bodies; incomplete acknowledgements become serialization errors. Avoid follow-up reads or inventing missing fields such as numeric id.

Extend shared execution for body-bearing POST/PATCH (expected 201) and bodyless DELETE (expected 200). JSON encoding stays internal. Resource implementations translate known fields into internal maps without exposing a map-based public request API. Keep redacted text representations and input-free exceptions. Do not retry writes in the SDK.

## Considered alternatives

- Reuse Project as every response: misleading because create returns only uuid and update omits id.
- Return void on delete: discards the documented acknowledgement and cannot validate its body.
- Use nullable record fields alone for PATCH: cannot distinguish omission and explicit null.
- Add a generic field-state abstraction: broader API and extra concepts without another immediate consumer.
- Reproduce every server validator locally: duplicates changing regex/normalization policies and can diverge across versions.

## Positive consequences

Typed, immutable public inputs and results; explicit PATCH semantics; shared transport and serialization; no new dependencies; no additional read-permission requirement for successful writes.

## Negative consequences and trade-offs

Additional small public model types. Builders have mutable state and are not thread-safe. Nullable name is sent as requested, but remote normalization is server-defined. Rejecting no-op updates is an SDK policy. Strict acknowledgement validation can expose an unexpected server response after a successful remote mutation; consumers must inspect state rather than retry blindly.

## Security and operational limits

Deleting a nonempty project is refused by the server; deleting an empty project also removes its environments, settings, and shared variables. Do not add client-side cascading cleanup or assume a timeout means failure. Default JDK TLS verification and redirect prevention remain enabled. SDK request serialization errors and remote parser errors omit potentially sensitive causes. No real infrastructure operations are authorized by these local tests.

## Evidence

See the [endpoint inventory](../api/supported-endpoints.md) for fixed commit 41fe331f8cfd26540eb6aaa0d3128458974380c1, controller validation, lifecycle hooks, permissions, and contract limitations. Local HTTPS tests do not establish compatibility with an installed Coolify release.
