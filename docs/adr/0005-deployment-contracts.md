# ADR 0005: Deployment contracts and partial outcomes

- Status: Proposed
- Date: 2026-12-07

## Context

The maintainer approved active listing, UUID lookup, application history, triggering, and cancellation in one delivery. The inspected controller differs from OpenAPI: trigger accepts JSON and UUID/tag selections return different envelopes. A 200 can contain skipped outcomes, and a batch can partially execute before an error.

## Proposed design

Expose a Deployments resource sharing ApiTransport. Keep immutable metadata, paginated history, request builders, and acknowledgements separate. Preserve unknown execution statuses as strings. Exclude logs and snapshots. Keep explicit pagination without automatic page traversal.

Normalize UUID deployments and tag details into typed per-resource results, retaining unassociated tag messages separately. Do not expose a success boolean or infer associations/completion from an execution UUID. Require meaningful outcomes and complete cancellation acknowledgements while tolerating additive fields.

Keep selection and preview validation local only where unambiguous. Default force to false and cancel_previous to none. Centralize query encoding and explicit POST success status; cancellation uses a bodyless POST. Configure snake_case naming internally in JsonCodec so public Java records use idiomatic camelCase without Jackson annotations. Existing payload maps keep exact wire keys.

## Alternatives and consequences

Separate UUID/tag response types would mirror wire shapes but complicate a single trigger operation. A generic map would sacrifice typed contracts. Normalization provides one result model while preserving messages and avoiding fabricated per-resource success. Source changes to either envelope require explicit implementation and tests.

Global internal snake_case naming avoids repetitive mapping records but requires regression tests for existing resources. No dependencies, endpoint registry, polling, retries, or automatic cleanup orchestration are introduced. Local HTTPS fixtures validate serialization, errors, pagination, and partial outcomes; real-instance compatibility remains unverified.

## Approved observability extension

The initial exclusion of logs is superseded within the newly approved scope by
[ADR 0016](0016-runtime-deployment-observability.md). Its additive raw-log/timestamp contracts preserve the existing
constructor and shared transport while documenting sensitive-read restrictions and record-component compatibility.
