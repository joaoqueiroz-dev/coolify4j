# Adding resources and evolving endpoint contracts

The supported API is organized by resource. HTTP and serialization details are shared, so adding a resource normally requires a model, a public resource interface, a small internal implementation, and a facade accessor.

## Workflow

1. Create or reuse an issue on the [coolify4j board](https://github.com/orgs/joaoqueiroz-dev/projects/11), approve scope, and move it to In progress.
2. Create a branch from current development with the relevant prefix.
3. Verify official documentation, OpenAPI, routes, and controller at a recorded revision. Record uncertain contracts instead of inventing them.
4. Add public models and resource methods under `resource.<name>`. Keep Jackson annotations and types out of the public contract.
5. Add the implementation under `internal.<name>`. Reuse `ApiTransport`, supplying the endpoint segments and response model type. Do not create a new HTTP client or codec per operation.
6. Register one resource instance in `CoolifyClient` and expose its public interface.
7. Add local contract tests and update [the endpoint inventory](../api/supported-endpoints.md), docs, and changelog.
8. Run clean verify and open the PR against development, referencing its issue. Move the issue to In review; Done follows merge and acceptance.

## Existing reference

- `Projects`: public synchronous resource contract.
- `Project`: immutable record containing known response properties.
- `DefaultProjects`: delegates `list()` to `transport.getList(Project.class, "projects")`.
- `DefaultProjects.get(uuid)`: validates the identifier and delegates to `transport.getObject(Project.class, "projects", uuid)`.
- `ApiTransport`: authentication, request timeout, execution, status handling, and content type validation.
- `ApiUri`: encodes individual path segments while preserving the configured origin.
- `JsonCodec`: strict known-field decoding with tolerance for additive fields.
- `Environments` / `DefaultEnvironments`: a second resource sharing the same transport. All methods take a project identifier; name-based lookups permit encoded spaces. Environment PATCH supplies its expected 200 status explicitly instead of using the project-specific 201 default.
- `Servers` / `DefaultServers`: core server operations reuse the same transport and typed request fields. Deletion passes explicit boolean query values to ApiUri.withQuery, which encodes keys and values separately while preserving the origin and encoded path. Temporary internal payload maps contain only fixed known keys; public models remain strongly typed.
- `Applications` / `DefaultApplications`: six creation origins share immutable configuration and fixed internal payload mapping. The shared transport retains status only for the concrete 201/200 creation-envelope distinction, supports list queries, and sends bodyless execution POSTs with query options.
- Write methods: map typed request values to a small internal payload with exactly the allowed keys; preserve explicit nulls. Use postObject/patchObject/deleteObject and operation-specific acknowledgement records rather than inventing a complete resource response.

These internal classes are public only where Java package boundaries require it; their package and Javadocs exclude them from the supported public API. There is no public transport SPI or generic endpoint registry.

## API changes

For a changed endpoint, update its small resource implementation and model, its contract tests, and inventory together. Additive fields are ignored by default; expose new fields deliberately. A changed path or response envelope needs explicit code and tests, rather than silent fallback across versions.

For new response forms, queries, or writes, extend the shared implementation only when required by the approved endpoint. Do not generalize existing operations into speculative endpoint registries or retry infrastructure. Review public compatibility and use an ADR for significant changes.

## Safety and limitations

The current transport supports GET list/object operations (200), POST object operations (explicit endpoint status, including 200/201, with optional body), PATCH object operations with an explicit endpoint status (project/variable 201, environment/application 200), PATCH list responses for variable bulk upsert (201), JSON PUT schedule replacements (200/201), and bodyless DELETE object operations (200). They share private request execution. JSON encoding and root decoding remain in JsonCodec. Request serialization failures and response decoding failures use a safe serialization exception; parser causes are discarded because they can contain secrets. Original transport causes are retained. Raw error response bodies and headers are not exposed. Development alpha.4 offers explicit, potentially sensitive structured message/field-error accessors; see [HTTP error diagnostics](../api/errors.md). Do not duplicate this decoder in resource implementations.

No SDK retry loop is present. The JDK may perform its own protocol-level recovery; the SDK does not promise exactly-once execution. Responses are currently buffered in memory without an SDK size cap. Application deployment history supports explicit skip/take pagination; no automatic traversal is performed. Revisit streaming and bounds with a concrete endpoint requirement. The Java 17 HTTP client has no public close API; clients should be reused rather than created per request.
