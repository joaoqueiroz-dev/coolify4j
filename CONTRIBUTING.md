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

There are no source files or automated tests yet. The build checks the repository foundation only. A Maven Wrapper and CI are not configured yet.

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

1. Create a focused branch, such as `docs/intellij-setup` or `feat/project-listing`.
2. Implement the agreed change and update related documentation.
3. Run relevant checks, including `mvn clean verify` when build or code changes apply.
4. Describe the problem, resulting behavior, validation, and limitations in the PR.
5. Add notable changes under Unreleased in [CHANGELOG.md](CHANGELOG.md).

Record significant architectural decisions in `docs/adr/`. Unapproved decisions must have status `Proposed`. The maintainer reviews and approves changes before merge. Do not publish artifacts, create releases, or push tags without explicit authorization.

## License

By submitting a contribution, you agree that it is provided under the project's Apache License 2.0. Preserve required third-party license and attribution notices. Do not submit material you are not entitled to contribute.
