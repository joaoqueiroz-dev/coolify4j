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

The build runs configuration and local HTTP tests using JUnit Jupiter, AssertJ, and WireMock. The SDK uses Jackson 3 at runtime. HTTPS tests generate an ephemeral localhost certificate using the JDK's `keytool`; no production credentials or Coolify instance are needed. The [Verify workflow](.github/workflows/verify.yml) runs on Java 17 and 21 and checks unsigned release artifacts plus a standalone consumer. A Maven Wrapper is not configured.

Use `mvn -Prelease "-Dgpg.skip=true" clean install` followed by
`mvn -f build-tools/consumer-smoke/pom.xml clean verify` to reproduce the CI packaging and consumer checks.
Skipping signing is only for local/CI verification; such artifacts are not publishable release bundles.
The [release guide](docs/development/releases.md) describes signing, namespace verification and publication authorization.

For write-timeout checks, prepare the shared HTTPS transport with the ordinary test client's deadline before using a
short-deadline client for the delayed mutation. Assert that the write reached the server once and that its timeout cause
is preserved. Preparation must not consume the deadline intended to exercise the write itself.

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

## Java formatting

Use the repository's [.editorconfig](.editorconfig) as the shared source of formatting settings for production code and tests:

- Indent with four spaces; target 120 characters per line and wrap long expressions for readability.
- Keep opening braces on the declaration line. Always use braces for `if`, `else`, `for`, `while`, and `do` bodies.
- Expand methods and constructors into multiple lines, including getters and builders. Put annotations on their own lines.
- Put one statement per line and separate methods with a blank line.
- Use explicit imports, including static imports. Group Java imports, other imports, and static imports separately.
- Prefer descriptive parameter/local names and clear blocks over compressed expressions.
- Apply the same conventions to tests. Keep arrange, action, and assertions easy to scan.

In IntelliJ IDEA, enable EditorConfig support under **Editor > Code Style**, then use **Reformat Code** (`Ctrl+Alt+L`) and **Optimize Imports** (`Ctrl+Alt+O`). The default Windows keymap is assumed. See the [official formatting documentation](https://www.jetbrains.com/help/idea/reformat-and-rearrange-code.html). No Maven formatting plugin is configured; `mvn clean verify` checks compilation and behavior, not style enforcement.

## Pull requests

### Branch workflow

- `main` holds production code.
- `development` is the integration branch and receives pull requests from work branches.
- Create each work branch from the latest `development`. Use a prefix matching the work: `feat/` for features, `bugfix/` for bug fixes, `docs/` for documentation, `refactor/` for refactoring, and `chore/` for maintenance. This applies to coding agents too.
- Open work pull requests against `development`, not `main`. Keep changes out of both shared branches until reviewed and merged.
- Promote validated changes from `development` to `main` through a separate maintainer-approved pull request. A merge does not authorize artifact publication or release creation.

```shell
git switch development
git pull --ff-only origin development
git switch -c feat/project-listing
```

1. Create or reuse an issue, add it to the [coolify4j board](https://github.com/orgs/joaoqueiroz-dev/projects/11), then create a focused branch from `development`.
2. Implement the agreed change and update related documentation.
3. Run relevant checks, including `mvn clean verify` when build or code changes apply.
4. Describe the problem, resulting behavior, validation, and limitations in the PR.
5. Add notable changes under Unreleased in [CHANGELOG.md](CHANGELOG.md).
6. Push the work branch and open a pull request with `development` as the base branch.

### Issue status

Use the existing board statuses: **Backlog** for unscheduled ideas, **Ready** for approved work, **In progress** while implementing, **In review** after opening the PR, and **Done** after merge and acceptance. Link the PR to its issue and leave the issue open during review. Because work PRs target `development`, issue closing keywords may not close an issue automatically; confirm its final state after merge.

See [Adding resources](docs/development/adding-resources.md) for implementation conventions and [Supported endpoints](docs/api/supported-endpoints.md) for contract references.

Record significant architectural decisions in `docs/adr/`. Unapproved decisions must have status `Proposed`. The maintainer reviews and approves changes before merge. Do not publish artifacts, create releases, or push tags without explicit authorization.

## License

By submitting a contribution, you agree that it is provided under the project's Apache License 2.0. Preserve required third-party license and attribution notices. Do not submit material you are not entitled to contribute.
