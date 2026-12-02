# Architecture overview

## Current foundation

The root Maven project is both parent and aggregator. Its only child, `coolify4j-sdk`, uses JAR packaging and inherits the Java 17 compilation target and UTF-8 encoding.

The SDK has no source code or runtime dependencies. Standard Maven source directories will be introduced with the first approved implementation. No Spring Boot starter, Maven plugin, BOM, or example module exists.

## Design constraints

- Keep the SDK independent of application frameworks and future integrations.
- Prefer small resource APIs and strongly typed models.
- Centralize HTTP communication and error handling when implemented.
- Keep implementation details outside the supported public contract.
- Base endpoint contracts on a recorded official API revision.
- Document only compatibility verified through actual tests.

## Pending decisions

Public signatures, endpoint scope, transport design, serialization dependencies, error contracts, concurrency guarantees, and testing dependencies remain subject to maintainer approval. Track significant decisions in [ADRs](../adr/README.md).

No Coolify version has been tested. There is no compatibility guarantee or publication configuration yet.
