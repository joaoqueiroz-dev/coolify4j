# Coolify4j

**The Java ecosystem for Coolify.**

Coolify4j is an independent, community-maintained Java SDK project for the Coolify REST API. Its goal is to provide a modern, type-safe, framework-independent integration for Java applications and infrastructure automation.

## Project status

The repository is in early development. The `coolify4j-sdk` module provides immutable client configuration, a shared HTTP transport, and project listing and lookup. See [supported endpoints and contract references](docs/api/supported-endpoints.md).

- Development version: `0.1.0-SNAPSHOT`.
- Minimum target Java version: 17.
- No artifacts have been published to Maven Central.
- No Coolify versions have been validated through real integration tests.

Further public API design, dependencies, and endpoint coverage require maintainer approval. There is no installable release yet.

## Getting started

Use a JDK 17 or newer and Maven 3.9.x. IntelliJ IDEA users can use bundled Maven.

Open the root `pom.xml` as a Maven project. See the [IntelliJ IDEA setup guide](docs/development/intellij-idea.md) for configuration and the first build.

From a terminal with Java and Maven configured:

```shell
mvn clean verify
```

This runs configuration and local HTTPS tests and packages the SDK JAR. Tests generate a temporary localhost certificate using the JDK's `keytool`; no Coolify instance is contacted. There is no application entry point or server to start.

## Client configuration

```java
import dev.joaoqueiroz.coolify4j.CoolifyClient;
import java.time.Duration;

CoolifyClient client = CoolifyClient.builder()
    .baseUrl("https://coolify.example.com")
    .apiToken(System.getenv("COOLIFY_TOKEN"))
    .connectTimeout(Duration.ofSeconds(5))
    .requestTimeout(Duration.ofSeconds(30))
    .build();
```

Construction validates configuration locally and makes no network requests. It does not verify token validity or permissions. Supply the complete token without a Bearer prefix. Tokens are preserved exactly and must contain only non-whitespace printable ASCII characters.

The HTTPS instance URL may have no path, `/`, `/api/v1`, or `/api/v1/`; it is normalized to `/api/v1` without a trailing slash. Custom ports and IPv6 hosts are supported. HTTP, other paths (including reverse-proxy prefixes), credentials, query strings, and fragments are rejected. Invalid configuration throws `IllegalArgumentException` at `build()` without echoing its input.

Connection and request timeouts default to 5 and 30 seconds and must be positive. The client is immutable and can be shared between threads; its mutable builder cannot. Reusing a builder does not change existing clients. Client and builder text representations redact configuration. No public token getter is provided; credentials remain in memory for the lifetime of their holders and are not securely erased.

## List projects

```java
import dev.joaoqueiroz.coolify4j.resource.project.Project;
import java.util.List;

List<Project> projects = client.projects().list();
Project project = client.projects().get("project-identifier");
```

This performs an authenticated `GET /api/v1/projects`, requiring read permission. The result is immutable; fields may be null if omitted or explicitly null, and unknown fields are ignored. Identifiers are opaque strings. New resources follow the [resource implementation guide](docs/development/adding-resources.md).

`get(uuid)` performs `GET /api/v1/projects/{uuid}` and returns the same project metadata model. Nested environments and other additional fields are ignored. The identifier must be nonblank, cannot contain whitespace or control characters, and cannot be `.` or `..`; it is encoded as one path segment without requiring RFC 4122 UUID syntax. Invalid identifiers fail locally with `IllegalArgumentException`. A missing project produces `CoolifyApiException` with status 404, not a null result.

HTTP failures throw `CoolifyApiException` with `statusCode()`. Connection failures, timeouts, and interruptions throw `CoolifyConnectionException`, preserving the transport cause and interrupt flag. Invalid JSON, incompatible field types, and unexpected success-response shapes or content types throw `CoolifySerializationException`. Error bodies and parser causes are intentionally excluded from diagnostics. No SDK retries are performed; redirects are not followed and normal JDK TLS verification remains enabled.

## Repository layout

```text
coolify4j/
├── .github/pull_request_template.md
├── coolify4j-sdk/pom.xml
├── docs/
│   ├── adr/README.md
│   ├── architecture/README.md
│   └── development/intellij-idea.md
├── pom.xml
├── AGENTS.md
├── CHANGELOG.md
├── CONTRIBUTING.md
├── LICENSE
├── README.md
└── SECURITY.md
```

Only the SDK module exists. Spring Boot integrations, a Maven plugin, and a BOM are future possibilities, not current deliverables.

## Contributing and security

Read [CONTRIBUTING.md](CONTRIBUTING.md) before contributing and [AGENTS.md](AGENTS.md) when using coding agents. Report security concerns according to [SECURITY.md](SECURITY.md). See [CHANGELOG.md](CHANGELOG.md) for development changes.

## Official API references

- [Coolify API overview](https://coolify.io/docs/api/overview)
- [Coolify source repository](https://github.com/coollabsio/coolify)

## License and independence

Licensed under the [Apache License 2.0](LICENSE).

Coolify4j is an independent, community-maintained open-source project. It is not affiliated with, endorsed by, or an official product of Coolify or coolLabs.

The Coolify name is used to identify compatibility with the Coolify REST API. All third-party trademarks belong to their respective owners.
