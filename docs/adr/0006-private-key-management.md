# ADR 0006: Private-key management and sensitive material

- Status: Proposed
- Date: 2026-12-08

## Context

The maintainer approved all five private-key operations in one PR. The official controller supports sensitive reads and registering/replacing private material. Creation accepts base64, but update does not use the same conversion. Model hooks can resynchronize SSH key files and connections.

## Proposed design

Add PrivateKeys through the existing resource pattern and shared transport, without dependencies. Immutable metadata preserves optional/redacted fields and future key types. Explicit private/public key accessors support authorized callers; all text representations redact content. Strings follow existing SDK conventions and cannot promise secure erasure. The alternative of omitting all private material would prevent supported sensitive reads, while a generic map would lose typed contracts.

Create transmits material unchanged with optional metadata. Partial updates distinguish omission from explicit null description, reject absent/blank supplied names or material, and snapshot the builder. Delegate cryptographic and server-specific validation to Coolify. Require UUID/message acknowledgements without a follow-up read or completion claim.

## Consequences

The caller must protect explicit accessor values. Deletion respects upstream in-use checks; no detach, generation, rotation orchestration, retries, or real-instance operations are added. Key synchronization can fail after the server stores an update, so an acknowledgement is not an end-to-end guarantee. Local HTTPS tests cover wire contracts, redaction, errors and write uncertainty; real-version compatibility remains unverified.
