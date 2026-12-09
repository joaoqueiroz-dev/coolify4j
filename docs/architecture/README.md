# Architecture overview

## Current foundation

The root Maven project is both parent and aggregator. Its only child, `coolify4j-sdk`, uses JAR packaging and inherits the Java 17 compilation target and UTF-8 encoding.

The SDK contains `CoolifyClient`, shared synchronous transport/JSON/query handling, and core project/environment/server list/get/create/update/delete operations, deployment management, private-key management, and core application management. Jackson 3 is the JSON runtime dependency; JUnit Jupiter, AssertJ, and WireMock are test-only dependencies. No Spring Boot starter, Maven plugin, BOM, or example module exists.

## Design constraints

- Keep the SDK independent of application frameworks and future integrations.
- Prefer small resource APIs and strongly typed models.
- Centralize HTTP communication and error handling when implemented.
- Keep implementation details outside the supported public contract.
- Base endpoint contracts on a recorded official API revision.
- Document only compatibility verified through actual tests.

## Pending decisions

The configuration and first HTTP delivery are approved in scope; see [ADR 0001](../adr/0001-client-configuration.md) and [ADR 0002](../adr/0002-shared-http-resource-design.md). The configuration, resource implementations, transport, and codec support concurrent use; the builder is not thread-safe. Further endpoints and changes to public contracts remain subject to maintainer approval.

`CoolifyClient` constructs one JDK HTTP client and one `ApiTransport`. It exposes public resource interfaces, starting with `Projects`, backed by small internal implementations. Those implementations supply the path and model type to the transport. `ApiUri` encodes separate path segments and `JsonCodec` owns Jackson configuration. New methods should extend these components only for concrete requirements, not introduce a generic endpoint registry or plugin system. See [Adding resources](../development/adding-resources.md).

List and object GET methods share one request execution path. Each decodes the expected JSON root shape; project lookup reuses the existing metadata record and intentionally ignores nested environment data.

Project writes share the same execution path, with explicit per-operation statuses and JSON encoding. Typed request contracts are separate from internal payload maps. The update builder tracks supplied fields independently from null values; distinct immutable acknowledgement records reflect each actual response. See [ADR 0003](../adr/0003-project-write-contracts.md).

`CoolifyClient` constructs one ApiTransport shared by Projects and Environments, not one transport per resource. Environment operations reuse the existing JSON and HTTP policies; only PATCH's endpoint-specific success status needed an internal overload. Environment metadata deliberately omits nested resources and dates until their public contracts are approved. The name-based selector accepts encoded spaces, unlike opaque project identifiers. Local HTTPS tests share certificate generation through a test-only fixture without changing production TLS behavior.

No Coolify version has been tested. There is no compatibility guarantee or publication configuration yet.

Servers share the same ApiTransport/JsonCodec as the other resources. Modern request fields use typed immutable builders, while temporary heterogeneous JSON payload maps stay internal. Update models track supplied fields independently of value, and enum types restrict outgoing role/proxy values without exposing Jackson. Metadata deliberately omits nested sensitive settings. Query encoding is shared in ApiUri and deletion sends all flags explicitly with conservative SDK defaults. See [ADR 0004](../adr/0004-server-management-contracts.md).

Deployments share that transport, with paginated history and explicit HTTP 200 POST operations. Typed trigger results retain partial outcomes and separate unassociated tag messages. Internal snake_case naming maps idiomatic Java metadata without public Jackson annotations. See [ADR 0005](../adr/0005-deployment-contracts.md).

PrivateKeys reuses shared transport with immutable sensitive metadata and partial updates. Explicit material accessors are available, while text representations redact content. See [ADR 0006](../adr/0006-private-key-management.md).

Applications reuse shared transport and one immutable configuration contract across six creation origins and partial update. Presence flags preserve explicit values, while an internal mapper owns fixed wire keys. Alternate creation statuses retain message-only outcomes. See [ADR 0007](../adr/0007-application-management.md).

Application environment-variable operations hang from Applications and share the same transport. A typed item distinguishes omitted values from explicit null, update selects key/preview, and bulk uses one PATCH returning a list. See [ADR 0008](../adr/0008-application-environment-variables.md).

Applications also expose typed storage operations, separating volume/file requests and metadata. Backup schedules use a concrete shared PUT decoder accepting 200/201; archive deletion is explicit in the public operation name. See [ADR 0009](../adr/0009-application-storage-and-backups.md).
