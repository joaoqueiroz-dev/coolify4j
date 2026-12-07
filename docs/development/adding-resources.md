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

These internal classes are public only where Java package boundaries require it; their package and Javadocs exclude them from the supported public API. There is no public transport SPI or generic endpoint registry.

## API changes

For a changed endpoint, update its small resource implementation and model, its contract tests, and inventory together. Additive fields are ignored by default; expose new fields deliberately. A changed path or response envelope needs explicit code and tests, rather than silent fallback across versions.

For new response forms, queries, or writes, extend the shared implementation only when required by the approved endpoint. Do not generalize the current list-only operation into speculative CRUD or retry infrastructure. Review public compatibility and use an ADR for significant changes.

## Safety and limitations

The current transport supports GET list and object operations expecting status 200. Both use the same private request execution path and differ only in JSON root decoding. It rejects redirects, unexpected statuses, wrong content types, and malformed JSON. Parser causes are discarded because they can contain secrets; original transport causes are retained. Error response bodies and headers are not exposed.

No SDK retry loop is present. The JDK may perform its own protocol-level recovery; the SDK does not promise exactly-once execution. Responses are currently buffered in memory and are not paginated or subject to an SDK size cap. Revisit streaming and bounds with a concrete endpoint requirement. The Java 17 HTTP client has no public close API; clients should be reused rather than created per request.
