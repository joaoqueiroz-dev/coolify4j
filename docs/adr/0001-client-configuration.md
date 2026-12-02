# ADR 0001: Minimum client configuration

- Status: Accepted for the minimum builder contract and test dependencies
- Date: 2026-12-01
- Decision owner: project maintainer
- Approval: the maintainer approved the proposed client builder, immutable configuration, validation, URL normalization, credential-safe diagnostics, JUnit Jupiter, and AssertJ in the development conversation.

## Context

The first implementation must establish configuration without prematurely implementing HTTP or exposing serializer and transport contracts.

## Decision

Use a final `CoolifyClient` with a nested mutable builder. Require a base URL and complete token; provide configurable positive connection and request timeouts, defaulting to 5 and 30 seconds. Store an immutable snapshot at build time. Expose the normalized URL and timeouts, but no public credential accessor. Use JUnit Jupiter and AssertJ only for tests.

Implementation policies for review: support HTTPS instance URLs and `/api/v1` URLs only; reject other paths, user information, queries, and fragments. Preserve tokens exactly while rejecting whitespace, controls, and non-ASCII characters. Validate at `build()` with input-free `IllegalArgumentException` messages. Redact client and builder text representations. These policies refine the approved contract and can be revised without expanding feature scope.

## Considered alternatives

- A separate public configuration class: adds public API surface without an immediate second consumer.
- A public configuration record: its generated accessors and text representation require extra care around secrets.
- HTTP support and custom reverse-proxy paths immediately: expands configuration policy before transport requirements are validated.

## Positive consequences

Small public API, no runtime dependencies, deterministic local validation, and immutable configuration that can be shared between threads. Reusing a builder cannot mutate existing clients.

## Negative consequences and trade-offs

Builders are not thread-safe. Plain HTTP development instances and custom proxy prefixes are not supported yet. Credentials remain as strings in memory; redacted diagnostics do not imply secure erasure. Package-private credential access is an implementation detail for future transport, not an external API.

## References and limits

The [official overview](https://coolify.io/docs/api/overview) and [authorization guide](https://coolify.io/docs/api/authorization), consulted on 2026-12-01, describe the `/api/v1` prefix and complete Bearer token. These are mutable documentation references, not a versioned compatibility claim. No endpoint, authentication check, or real-instance test is implemented in this delivery.
