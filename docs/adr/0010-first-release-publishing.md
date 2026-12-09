# ADR 0010: First-alpha packaging and publication

- Date: 2026-12-09
- Status: Proposed implementation policy within the maintainer-approved publication-preparation scope
- Decision owner: Maintainer

## Context

The SDK has local contract coverage and no published version or real-instance compatibility claim. The maintainer
approved preparing the first alpha and confirmed ownership of `joaoqueiroz.dev`. Namespace verification, signing keys,
real-instance testing, promotion to main and public publication remain separate operational steps.

## Proposed implementation

Prepare `0.1.0-alpha.1` with the existing coordinates. An explicit `release` Maven profile attaches source and strict
Javadoc JARs, signs the parent POM and SDK artifacts with Maven GPG, and uses the Sonatype Central publishing extension.
`central.skipUpload=true` creates only a local bundle; explicitly overriding it permits upload for Portal validation.
`autoPublish=false` keeps the final publication action in the Portal. Normal verification requires no signing key.

Java 17/21 CI runs unsigned release packaging and a standalone consumer outside the reactor. CI has read-only repository
access, no publishing credentials and no release/tag trigger. A separate maintainer-approved PR promotes to main.

## Alternatives and trade-offs

- Automatic publication on tags reduces manual work but is unnecessary for an unvalidated first release.
- Manual bundle assembly avoids a Maven extension but duplicates metadata, checksum and multi-module staging logic.
- An `io.github` namespace avoids DNS verification but changes the established coordinates despite owned-domain access.
- Keeping signing opt-in avoids requiring contributor keys. CI verifies packaging, not publisher identity or Portal access.
- Release artifacts are immutable after publication. Corrections require a new version; no automatic rollback is promised.

## Follow-up

Verify the namespace, configure a real maintainer signing key and token outside Git, validate an isolated Coolify version,
review the signed bundle, and obtain explicit approval for promotion, tag/release creation and publication. No new
runtime dependency or SDK integration module is introduced by this decision.
