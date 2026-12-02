# Agent instructions

## Project and current scope

Coolify4j is an independent, community-maintained Java SDK for the Coolify REST API. It is not an official Coolify or coolLabs product.

- Coordinates: `dev.joaoqueiroz.coolify4j:coolify4j-sdk:0.1.0-SNAPSHOT`.
- Base package: `dev.joaoqueiroz.coolify4j`.
- License: Apache License 2.0.

The repository is in its foundation stage. The parent POM aggregates only `coolify4j-sdk`. There is no SDK implementation, test suite, CI, or published artifact yet. Add source directories with real source files rather than placeholder classes.

The maintainer authorized repository scaffolding and documentation. Earlier discovery recommendations remain proposals, not blanket approval to implement the SDK. Confirm intended feature scope before starting production functionality. Do not create future integration modules without approval.

## Communication and decisions

- Communicate with the maintainer in Brazilian Portuguese.
- Write code, comments, Javadocs, errors, shared documentation, and commit messages in English.
- Explain meaningful decisions, alternatives, and trade-offs.
- Keep solutions incremental and proportional to actual needs.
- Obtain maintainer alignment for significant architectural changes and dependencies not already authorized.
- Record significant decisions in `docs/adr/`; unapproved decisions have status `Proposed`.
- Preserve user changes and avoid unrelated modifications.

## Technical rules

- Target Java 17. Use Maven and centralize shared configuration in the parent POM.
- Do not add Spring, Jakarta EE, Lombok, or application frameworks to the SDK.
- Java HttpClient, Jackson, JUnit Jupiter, AssertJ, WireMock, and JaCoCo are candidates. Only the compiler plugin is configured; dependency selection remains subject to the approved task.
- Prefer strongly typed, immutable models and documented public contracts.
- Centralize transport, URI encoding, authentication, serialization, and error handling when implemented.
- Keep implementation details outside the supported public API. Use package-private visibility where practical.
- Design and verify thread safety rather than assuming it.
- Do not hide errors behind null, empty results, or success. Preserve causes safely when translating failures.

## API verification

Before implementing an operation, consult the [official API documentation](https://coolify.io/docs/api/overview) and [upstream source](https://github.com/coollabsio/coolify).

Record the version or commit and verify method, path, parameters, authentication, permissions, schemas, errors, asynchronous behavior, and documented idempotency guarantees.

Do not invent contracts or assume generated OpenAPI schemas are complete. Maintain an implemented-endpoint inventory and versions actually tested when implementation starts. Do not claim compatibility from documentation review alone.

## Security

- Never commit credentials or expose them in logs, exceptions, examples, or object representations.
- Avoid logging bodies that could contain secrets.
- Validate URLs, preserve TLS verification, and prevent redirects from leaking credentials.
- Enable real integration tests explicitly, using authorized isolated environments and dedicated tokens.
- Never perform destructive real infrastructure operations without explicit authorization.
- Do not add automatic retries for writes without sufficient guarantees and an approved policy.
- Do not publish artifacts, create releases, push tags, or deploy externally without explicit authorization.

## Verification and completion

Run `mvn clean verify` from the root when relevant. Configure Java and Maven, or use IntelliJ's bundled Maven. See `docs/development/intellij-idea.md`.

Add behavioral tests with functionality. Do not add artificial tests for an empty scaffold, disable checks to obtain a green build, or claim execution that did not occur.

Report changes, relevant decisions, checks actually run and results, and material limitations. Keep documentation consistent with actual repository capabilities.
