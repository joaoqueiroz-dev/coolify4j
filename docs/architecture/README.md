# Architecture overview

## Current foundation

The root Maven project is both parent and aggregator. Its only child, `coolify4j-sdk`, uses JAR packaging and inherits the Java 17 compilation target and UTF-8 encoding.

The SDK contains `CoolifyClient` configuration and builder tests, with no runtime dependencies. JUnit Jupiter and AssertJ are test-only dependencies. No HTTP operations, Spring Boot starter, Maven plugin, BOM, or example module exists.

## Design constraints

- Keep the SDK independent of application frameworks and future integrations.
- Prefer small resource APIs and strongly typed models.
- Centralize HTTP communication and error handling when implemented.
- Keep implementation details outside the supported public contract.
- Base endpoint contracts on a recorded official API revision.
- Document only compatibility verified through actual tests.

## Pending decisions

The minimum client builder contract and configuration tests are approved; see [ADR 0001](../adr/0001-client-configuration.md). The immutable configuration can be shared between threads, while the builder is not thread-safe. Further signatures, endpoints, transport, serialization, HTTP error contracts, and integration testing dependencies remain subject to maintainer approval.

No Coolify version has been tested. There is no compatibility guarantee or publication configuration yet.
