# Standalone Maven consumer check

This project deliberately has no parent and is not a reactor module. It resolves the installed SDK POM, its published
parent POM and transitive runtime dependencies through Maven, compiles public API usage and constructs a client.
It contacts no Coolify instance and uses no real token. Missing runtime dependencies fail client construction.
This is a packaging smoke check, not a real-instance compatibility test or a published example artifact.

The additional `consumer.LocalCoolifySmoke` main is invoked only by the
[opt-in local lab helper](../local-coolify/README.md). It is not run by this project's ordinary verify lifecycle and
refuses every URL except the lab's fixed HTTPS loopback address.

From the repository root, with Java 17 or 21 and Maven configured:

```shell
mvn -Prelease "-Dgpg.skip=true" clean install
mvn -f build-tools/consumer-smoke/pom.xml clean verify
```

Use the same local Maven repository for both commands. `install` writes to that local cache; it does not upload to Central.
The consumer's `coolify4j.version` defaults to the checkout version, currently `0.1.0-alpha.4-SNAPSHOT`, and must match
both reactor POMs for the local-install check. To verify the already-published alpha, override the dependency version
and use a new empty local repository to prove Central resolution rather than reuse a local installation:

Run a published-version check from a checkout of that release's tag. The consumer source evolves with development;
for example, the current error-diagnostics accessors do not exist in `0.1.0-alpha.3`. A dependency-version override alone does not
make consumer source using newer APIs compatible with an older SDK.

```shell
mvn -f build-tools/consumer-smoke/pom.xml "-Dcoolify4j.version=0.1.0-alpha.3" "-Dmaven.repo.local=target/central-consumer-cache" clean verify
```

Use a fresh cache path outside the consumer's own `target` directory when repeating this check. Do not publish this
project or include it in the root module list. Signing is intentionally skipped in the first command above; follow the
[release guide](../../docs/development/releases.md) to build a signed bundle for publication.
