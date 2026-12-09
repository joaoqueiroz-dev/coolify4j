# ADR 0011: Versioned Javadoc from published artifacts

- Date: 2026-12-09
- Status: Proposed implementation policy within the approved GitHub Pages scope
- Decision owner: Maintainer

## Context

The first SDK alpha is available on Maven Central, including its Javadoc JAR. Users need browsable documentation
for the release they consume. Documentation rebuilt from the current development branch can differ from that release.

## Decision

Prepare a manually dispatched, main-only GitHub Pages workflow that extracts published Javadoc JARs from the fixed
Maven Central origin after checking their SHA-256 checksums. Keep one directory per release and a small root index.
An explicit version manifest makes every build reconstruct all supported documentation versions; the dispatch input
selects the featured version and must belong to that inventory. Review manifest updates through the usual PR workflow.

Build and deployment are separate jobs. Only deployment receives Pages write/OIDC permissions and uses `github-pages`.
Ordinary CI tests the builder and prepares the site with read-only permissions. No SDK dependency is added.
Activation, environment configuration and initial deployment remain separate maintainer-authorized operations.

## Alternatives and consequences

- Building from release tags would require Java/Maven and could drift from the actual published Javadoc artifact.
- A `gh-pages` branch would require repository content writes and generated-file history.
- Hosting through a third-party Javadoc service remains possible; Pages provides a repository-managed entry point.

The site follows published artifacts exactly, and old URLs survive later deployments while their manifest entries remain.
Every build depends on Maven Central availability and downloads all listed versions. The small inventory must be updated
as releases are published. Checksums provide transfer integrity; this build does not independently verify GPG signatures.
