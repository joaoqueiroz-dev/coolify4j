# ADR 0010: First-alpha packaging and publication

- Date: 2026-12-09
- Status: Proposed implementation policy within the maintainer-approved publication-preparation scope
- Decision owner: Maintainer

## Context

The SDK has local contract coverage and no published version or real-instance compatibility claim. The maintainer
approved preparing the first alpha, confirmed ownership of `joaoqueiroz.dev`, reported namespace verification complete,
and requested signing through GitHub CI. Real signing keys, real-instance testing, promotion to main and public
publication remain separate operational steps.

## Proposed implementation

Prepare `0.1.0-alpha.1` with the existing coordinates. An explicit `release` Maven profile attaches source and strict
Javadoc JARs, signs the parent POM and SDK artifacts with Maven GPG, and uses the Sonatype Central publishing extension.
`central.skipUpload=true` creates only a local bundle; explicitly overriding it permits upload for Portal validation.
`autoPublish=false` keeps the final publication action in the Portal. Normal verification requires no signing key.

Java 17/21 verification runs unsigned release packaging, release-guard checks and a standalone consumer outside the
reactor. It is reusable by the manual release workflow and has no publishing credentials.

The manual signing workflow validates an existing release tag, version/coordinates, publication settings and the exact
dispatched main commit before verification and again before signing. The operator must configure a protected
`maven-central` environment restricted to main, with required review and signing/token secrets. A Java BC signer reads
the private key from a step-scoped environment variable; no private-key file is written or cached by this workflow.
The default run creates a downloadable signed bundle. An explicit upload input sends it for Portal validation, preserving
manual final publication. Workflows have read-only repository access and create no tags or GitHub releases.
A separate maintainer-approved PR promotes to main.

## Alternatives and trade-offs

- Automatic publication on tags reduces manual work but is unnecessary for an unvalidated first release.
- Manual bundle assembly avoids a Maven extension but duplicates metadata, checksum and multi-module staging logic.
- An `io.github` namespace avoids DNS verification but changes the established coordinates despite owned-domain access.
- Keeping signing opt-in avoids requiring contributor keys. Ordinary CI verifies packaging, not publisher identity or
  Portal access. Actual CI signing depends on the operator's protected environment and existing private key.
- Release artifacts are immutable after publication. Corrections require a new version; no automatic rollback is promised.

## Follow-up

The first manual release run stopped before signing on an intermittent test-preparation timeout. The next unpublished
candidate is `0.1.0-alpha.2`; the existing `v0.1.0-alpha.1` tag is preserved. This corrects test preparation and advances
candidate metadata without changing SDK timeout or retry behavior.

Confirm Portal access, configure a real maintainer signing key and token outside Git, validate an isolated Coolify version,
review the signed bundle, and obtain explicit approval for promotion, tag/release creation and publication. No new
runtime dependency or SDK integration module is introduced by this decision.
