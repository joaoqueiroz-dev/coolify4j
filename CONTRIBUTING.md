# Contributing to Coolify4j

Coolify4j is in its foundation stage. SDK contracts and endpoint coverage are still being planned.

## Discuss the scope

Use a GitHub issue to describe a bug or propose a focused enhancement. Discuss architectural changes, new dependencies, and public API changes with the maintainer before implementing them. Use [SECURITY.md](SECURITY.md) for vulnerability reports.

The current scope is the Java SDK. Do not add speculative modules, framework integrations, or unrelated features.

## Development environment

- JDK 17 or newer; Java 17 is the compilation target.
- Maven 3.9.x, installed locally or bundled with IntelliJ IDEA.
- Git.

See [IntelliJ IDEA setup](docs/development/intellij-idea.md). From the root Maven project:

```shell
mvn clean verify
```

The build runs configuration tests using JUnit Jupiter and AssertJ. These are test-only dependencies; the SDK has no runtime dependencies. HTTP integration tests, a Maven Wrapper, and CI are not configured yet.

## Engineering conventions

- Write source code, comments, Javadocs, errors, commit messages, and shared documentation in English.
- Conversations with the maintainer may use Brazilian Portuguese.
- Keep changes small, cohesive, and within the agreed scope.
- Prefer simple code, composition, immutable data, and minimal dependencies.
- Keep the SDK independent of application frameworks.
- Document public contracts and nontrivial behavior.
- Verify endpoints against official documentation and record the reference revision.
- Add behavioral tests with functionality. Never claim checks were run unless they were.
- Do not expose secrets or sensitive bodies in logs or exceptions.
- Use authorized isolated environments for real API tests. Destructive infrastructure operations require explicit authorization.

## Pull requests

### Branch workflow

- `main` holds production code.
- `development` is the integration branch and receives pull requests from work branches.
- Create each work branch from the latest `development`. Coding agents use the `codex/` prefix, for example `codex/feat-client-configuration`; other contributors may use `feat/`, `fix/`, or `docs/` prefixes.
- Open work pull requests against `development`, not `main`. Keep changes out of both shared branches until reviewed and merged.
- Promote validated changes from `development` to `main` through a separate maintainer-approved pull request. A merge does not authorize artifact publication or release creation.

```shell
git switch development
git pull --ff-only origin development
git switch -c feat/project-listing
```

1. Create a focused work branch from `development`.
2. Implement the agreed change and update related documentation.
3. Run relevant checks, including `mvn clean verify` when build or code changes apply.
4. Describe the problem, resulting behavior, validation, and limitations in the PR.
5. Add notable changes under Unreleased in [CHANGELOG.md](CHANGELOG.md).
6. Push the work branch and open a pull request with `development` as the base branch.

Record significant architectural decisions in `docs/adr/`. Unapproved decisions must have status `Proposed`. The maintainer reviews and approves changes before merge. Do not publish artifacts, create releases, or push tags without explicit authorization.

## License

By submitting a contribution, you agree that it is provided under the project's Apache License 2.0. Preserve required third-party license and attribution notices. Do not submit material you are not entitled to contribute.
