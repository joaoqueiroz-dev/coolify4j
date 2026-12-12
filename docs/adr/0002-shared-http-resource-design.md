# ADR 0002: Shared HTTP execution and resource contracts

- Status: Proposed
- Date: 2026-12-07
- Decision owner: project maintainer
- Scope approval: the maintainer approved HTTP transport, Jackson, project listing, WireMock tests, and ease of adding resources. This record proposes the detailed implementation for review.

## Context

New resources should reuse URL handling, authentication, execution, JSON decoding, and errors. Generated schemas can be incomplete and should not dictate the public API. The first endpoint is a read-only project list.

## Proposed decision

Use Java HttpClient with one instance per client, configured connection timeout and disabled redirects. Share an immutable transport and Jackson 3 JsonMapper across resource implementations. Apply the request timeout to every request.

Expose a public resource interface and immutable model per resource, with small implementations under internal packages. Keep Jackson and transport types outside supported public signatures. Internal classes may need public visibility across Java packages, but remain unsupported implementation details.

Start with GET list support only. Encode each path segment separately, send complete Bearer credentials, require expected status and JSON content type, and return immutable lists. Unknown properties are tolerated while incompatible known-field types and response shapes fail explicitly.

Use four exception types: base SDK error, HTTP error with status, connection error retaining cause, and serialization error. Do not retain remote error bodies, headers, or parser causes that could expose response content. Preserve the interrupt flag on interruption.

Follow-up: [ADR 0017](0017-http-error-diagnostics.md) proposes explicit structured error accessors in alpha.4, while
keeping generic exception text and Java serialization free of remote diagnostic content.

## Alternatives

- Put HTTP logic in each resource: initially convenient, but duplicates security and error policies.
- Use a generic endpoint registry or public pluggable transport: broader extension surface without a concrete requirement.
- Generate all resources: faster broad coverage but propagates schema gaps and complicates a curated public API.
- Use Jackson 2: compatible with many existing applications, but Jackson 3 aligns with the Java 17 baseline and uses a separate databind namespace.
- Use a mature third-party HTTP client: more transport controls, but additional dependencies without current need.

## Positive consequences

New list resources supply path and type while sharing consistent HTTP behavior. Public consumers use only JDK and SDK types. Codec and transport configuration are stable for concurrent use.

## Negative consequences and trade-offs

No public custom transport or TLS API is introduced. Tests use package-private injection of a JDK HTTP client with a scoped test trust store. This does not disable production TLS verification. Local certificates are generated into temporary storage using keytool, without modifying global trust.

Jackson 3 adds runtime core/databind dependencies and its annotation dependency. WireMock's Jetty, logging, and Jackson 2 dependencies remain test-scoped; WireMock and Jackson are Apache-2.0 licensed. Pin versions and inspect dependency resolution. No vulnerability-free claim follows from a successful build.

Responses are buffered in memory without an SDK size cap. HTTP failures expose only status, limiting diagnostics. Safe parser failures omit original parser causes deliberately. Automatic retries, rate-limit scheduling, query encoding, writes, polling, and additional endpoints remain out of scope.

## Validation

Use local HTTPS tests for the first resource and shared URI behavior. Inspect official contracts at a fixed revision and maintain the endpoint inventory. Real Coolify compatibility requires a separate authorized isolated integration run.
