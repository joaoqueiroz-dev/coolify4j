# ADR 0016: Runtime logs and deployment observability

- Date: 2026-12-10
- Status: Proposed implementation policy within the approved observability scope
- Decision owner: Maintainer

## Context

Boreal needs application/database runtime output and deployment log snapshots/timestamps. The SDK already supports
application/database/deployment resource contracts, but its deployment model intentionally omitted logs and dates.
Runtime and build logs may contain sensitive data; availability depends on token abilities and resource policy.

## Decision

Add application and standalone database log reads to their existing resources, reusing ApiTransport query encoding and
strict object decoding. Use immutable typed options, a shared explicit last-lines/all-lines selector and a sensitive
string response. Application container selection remains application-specific. Record server-side sanitization and
accepted query bounds rather than promising ANSI output or modeling an unsupported streaming protocol.

Extend Deployment with nullable raw logs and upstream timestamp strings. Keep its original six-argument constructor,
initializing new fields to null, so previously compiled constructor calls still link. The new canonical record constructor,
record-component reflection, equality and hashing include the additional fields; this is an intentional documented
pre-1.0 contract evolution. Preserve the existing redacted toString. Do not interpret raw stored log JSON or infer durations
from updated_at; callers decide how to use actual timestamps according to their upstream semantics.

No new transport, codec extension, dependency, automatic refresh, retry loop, permission preflight or real-instance
operation is introduced. Existing deployment list/get/history return the new metadata only when present/permitted.
Missing/hidden logs remain null and empty logs remain distinguishable from absence.

## Alternatives and consequences

- A new parallel deployment DTO would duplicate the same endpoint and split history/lookup contracts for consumers.
- Parsing the inner serialized log payload would couple this delivery to an additional evolving schema and error policy.
- Treating updated_at as a finish time can report incorrect duration while deployment logs or metadata are still changing.
- Polling and ANSI formatting belong to concrete consumer workflows, not implicit behavior in synchronous SDK getters.

The API remains small and additive at call sites, with explicit record-shape consequences. Real Coolify versions remain
unvalidated; publication and Boreal dependency adoption require separately authorized release work.
