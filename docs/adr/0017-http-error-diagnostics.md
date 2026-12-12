# ADR 0017: Structured HTTP error diagnostics through explicit accessors

- Status: Proposed
- Date: 2026-12-12
- Decision owner: project maintainer
- Scope approval: the maintainer requested runtime API error messages after a database-creation 422 in Boreal.
  This record proposes the detailed public API and handling policy for review.

## Context

ADR 0002 deliberately retained HTTP status only. This prevents accidental body leakage but means an integration cannot
identify fields rejected by the server. The official API documents a string message and field-keyed errors; the pinned
v4.7.10 controller uses both string arrays and individual strings. Remote error text may echo secrets.

## Proposed decision

Partially revise ADR 0002's status-only limitation by adding apiMessage() and immutable validationErrors() to the existing
final CoolifyApiException, preserving its original constructor and status semantics. Decode only known message/errors
fields in the shared JSON codec for JSON-labeled unexpected responses. Keep getMessage(), localized text, toString()
and stack traces generic; exclude diagnostics from Java serialization using transient fields and null/empty fallbacks.
No Jackson types enter the supported public API and no dependency is added.

Retain original text only through explicit accessors, as with existing sensitive SDK models. Do not promise that
unknown server text is sanitized. The application must review/redact it before presentation and keep it out of logs
and telemetry. Raw bodies/headers, request configuration and parsing causes are not retained in the HTTP exception.

Decode errors best effort. Non-JSON/malformed/oversized bodies preserve status-only behavior; unsupported individual
fields are ignored without coercion. Bound diagnostic parsing to 64 KiB. This does not add a streaming transport or
bound Java HttpClient's existing byte-array response buffering. No retries or operation preflights are added.

## Alternatives

- Include the remote message in getMessage(): convenient, but it flows into ordinary logging and stack traces.
- Retain the raw response body: broader diagnostics, but unnecessary retention and an unbounded public response contract.
- Regex-redact arbitrary server text: cannot guarantee removal of unknown secrets and can change the diagnostic meaning.
- Require a new client-wide opt-in flag: broader configuration surface; explicit sensitive accessors address the concrete
  need while preserving existing generic exception reporting behavior.
- Expose only field keys: avoids message text but does not explain validation reasons, and dynamic keys may also be sensitive.

## Consequences and verification

Existing status-based callers retain their behavior. Consumers must adopt new explicit accessors to show reviewed
diagnostics. Remote messages/keys/lists remain sensitive in memory; Java serialization intentionally loses them.
Unknown error schemas and bodies above the limit may provide no details, without hiding the HTTP failure.

Verify the shared transport over local HTTPS for all supported verbs, malformed and non-JSON failures, size boundaries,
immutable snapshots, preserved status/no retries, generic exception output and serialized diagnostic exclusion.
The production database 422 remains undiagnosed by this policy change; real calls and publication require separate scope.
