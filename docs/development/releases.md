# Releases and Maven Central publishing

The first published alpha is `dev.joaoqueiroz.coolify4j:coolify4j-sdk:0.1.0-alpha.2`, released on 2026-12-09 and targeting
Java 17. Its parent POM, main/source/Javadoc JARs and signatures are available on Maven Central. The release tag
`v0.1.0-alpha.2` stays at commit `fa51d1484d7a454ad6db160e43940875979e3f74`.
Public artifact consumption was verified on Java 17 and 21 with separate empty Maven caches.

The latest published alpha is `0.1.0-alpha.3`, released on 2026-12-11. The immutable `v0.1.0-alpha.3` tag identifies
main commit `985656619fd7853f6e1981f9909ee9798eced2e9`. Protected release workflow
[48829419216](https://github.com/joaoqueiroz-dev/coolify4j/actions/runs/48829419216) passed Java 17/21 verification,
signed the bundle and uploaded it for validation; the maintainer performed final publication in the Portal.
All 30 public files match the signed bundle, and independent consumers resolved the parent and SDK from Central on
Java 17 and 21 using separate initially empty caches. See the [release notes and validation plan](../releases/0.1.0-alpha.3.md).
The current development checkout uses `0.1.0-alpha.4-SNAPSHOT` in the parent, SDK and consumer, with SCM `HEAD`.
Do not publish these changes under the already released alpha.3 coordinates or move its tag.
The workflow requires an explicit release version and rejects snapshot versions or inconsistent POM/tag metadata before signing.

The existing `v0.1.0-alpha.1` tag stays on its original commit. Its first manual release run stopped during Java 21
verification, before signing, because a test's HTTPS preparation incorrectly used its short mutation deadline.
The published `0.1.0-alpha.2` corrects that test setup. Neither existing tag should be moved, and an already-published
version must not be reused for new development or uploaded again.

This guide separates local preparation, upload for validation and irreversible public publication. A work PR or merge
does not authorize uploading, creating tags/releases, changing DNS or operating real infrastructure. The maintainer
performs or explicitly authorizes those steps. Verification CI has no publishing credentials. A separate manual workflow
can sign and optionally upload using a maintainer-configured protected environment; final publication stays in the Portal.

## Verify ownership of joaoqueiroz.dev

1. Sign in or register at [Central Publisher Portal](https://central.sonatype.com/).
2. Open the account menu, **View Namespaces**, then **Add Namespace**.
3. Request **`dev.joaoqueiroz`**, the reverse of the owned domain. This covers the existing
   `dev.joaoqueiroz.coolify4j` group. Do not request the full group as a DNS namespace: that would refer to a different
   domain (`coolify4j.joaoqueiroz.dev`).
4. Copy the **Verification Key** generated for that namespace.
5. In the DNS provider that hosts the authoritative zone for `joaoqueiroz.dev`, add a new record:

   | Field | Value |
   | --- | --- |
   | Type | `TXT` |
   | Name / Host | `@`, or `joaoqueiroz.dev` if the provider requires a full name |
   | Value / Content | The exact Verification Key from Sonatype |
   | TTL | Provider default, or 300 seconds if available |

   Add a separate TXT record. Preserve existing SPF, DKIM, DMARC and other verification records. Do not create the
   record under `www`, `dev`, `_sonatype` or `maven-central` unless Sonatype explicitly changes its instructions.
6. Before asking Sonatype to verify, confirm the TXT value is publicly visible. On Windows PowerShell:

   ```powershell
   Resolve-DnsName joaoqueiroz.dev -Type NS
   Resolve-DnsName joaoqueiroz.dev -Type TXT
   Resolve-DnsName joaoqueiroz.dev -Type TXT -Server 1.1.1.1
   ```

   NS records help identify which provider actually serves the zone; it may differ from the domain registrar.
   DNS caches can delay visibility. A DNS TXT verification value is public; it is not the publishing token.
7. Only after the record resolves correctly, return to the Portal and select **Verify Namespace**. Wait for **Verified**.
   Starting verification too early can cache a negative DNS result and delay the process.
8. Retain access to the domain and the Portal account. Domain ownership alone does not establish that the Portal has
   granted publishing access. Keep the verification record unless Sonatype instructs otherwise.

See the official [namespace verification guide](https://central.sonatype.org/register/namespace/).
No website deployment or change of Java packages, repository name or Maven coordinates is required for DNS verification.

## Configure publisher credentials outside Git

After verification, generate a **user token** in the Portal. Its token username/password pair is different from your
interactive login. Merge the [example server configuration](central-settings.xml.example) into your user Maven settings
(`%USERPROFILE%\.m2\settings.xml` on Windows), or use an external settings file with Maven's `-s` option.
Preserve any existing servers and mirrors. The publishing server ID must be `central`.

The example resolves `CENTRAL_USERNAME` and `CENTRAL_PASSWORD` from the process environment. Supply them through a
password manager or another local secret mechanism. Do not put token values in the POM, command-line properties, Git,
screenshots or build logs. Avoid debug output and effective-settings dumps in an authenticated publication session.
Neither credentials nor namespace access are needed for ordinary CI or local-only bundle generation.

## Configure a real signing key

Install GnuPG (for example Gpg4win on Windows) and make `gpg` available on PATH. Create or select a maintainer-owned
signing key outside the repository, with a protected private key and a backed-up recovery/revocation plan:

```shell
gpg --full-generate-key
gpg --list-secret-keys --keyid-format LONG
```

Use a supported signing algorithm, a suitable expiry date and the intended public identity. Publish only the public key
to a keyserver accepted by Sonatype, for example:

```shell
gpg --keyserver hkps://keyserver.ubuntu.com --send-keys YOUR_FULL_FINGERPRINT
```

Replace `YOUR_FULL_FINGERPRINT` with the public full fingerprint. Confirm that the public key can be retrieved before
uploading a signed bundle. Never export or share the private key through this repository or chat.
Use the local GPG agent for interactive passphrase entry. For noninteractive signing, the Maven plugin supports
`MAVEN_GPG_PASSPHRASE` from a protected process environment; never use `-Dgpg.passphrase=...`.
An optional `"-Dgpg.keyname=YOUR_FULL_FINGERPRINT"` selects the signing identity for the local GPG executable.
GitHub signing uses the Maven plugin's Java BC signer, with `MAVEN_GPG_KEY_FINGERPRINT` selecting the exported key.

The release profile enables GPG best-practice checks. See [Sonatype's GPG guide](https://central.sonatype.org/publish/requirements/gpg/)
and the [Maven GPG plugin](https://maven.apache.org/plugins/maven-gpg-plugin/usage.html).

## Prepare the next release candidate

Complete the agreed changes on work branches and integrate them through `development`. In a reviewed release-preparation
PR, set the parent version, SDK parent reference and consumer's `coolify4j.version` to the agreed non-snapshot candidate
(for example `0.1.0-alpha.3`), and set the root SCM tag to `vVERSION`. Review the changelog and release limitations.
Publish the parent POM with the SDK so consumers can resolve inherited dependency versions and metadata.

This preparation does not create a tag or authorize promotion, signing, uploading or publishing. Follow the separate
approved steps below. After publication, move all three development versions to the next snapshot and restore SCM `HEAD`.
Release-guard tests build disposable release metadata independently of the checkout's development version.

## Verify development and candidate builds locally

Use Maven 3.9.x and JDK 17 or 21. Run from the root and do not use parallel Maven builds for the timing-sensitive HTTPS
tests. The Java target remains 17. PowerShell users should quote `-D` arguments containing dots, as shown below.

```shell
mvn clean verify
mvn -Prelease "-Dgpg.skip=true" clean install
mvn -f build-tools/consumer-smoke/pom.xml clean verify
```

Repeat release packaging and the consumer check on both Java 17 and 21. CI runs those two checks with a Java matrix.
The unsigned check deliberately needs no signing key; it is not a publishable release bundle. The standalone consumer
has no reactor parent and resolves both installed POMs and Jackson transitively. It never contacts Coolify.

Check that the SDK `target` directory contains the main JAR, `-sources.jar` and `-javadoc.jar` for the candidate.
Inspect their contents, the Apache license, effective metadata and runtime dependencies. Test dependencies must not
become consumer runtime dependencies. The release profile fails Javadocs on warnings; external Java API-link detection
is disabled so documentation generation does not depend on an Oracle documentation service being available.

After configuring the real signing key, this command runs verification, signs artifacts and builds the local bundle:

```shell
mvn -Prelease clean deploy
```

`central.skipUpload` defaults to **true**. Despite the lifecycle name `deploy`, this configured command creates a local
bundle and does not upload it. Look for `target/central-publishing/central-bundle.zip` in the reactor output and use the
path printed by the plugin. Inspect the ZIP: it must contain the parent POM, SDK POM, main/source/Javadoc JARs, their
`.asc` signatures and checksums. A successful local command is not evidence that Sonatype accepted the namespace,
metadata or signing key. Never upload a bundle signed with a disposable test key.

## Sign with GitHub Actions

Signing can run on GitHub's Ubuntu runner; release operations do not require Gpg4win on the maintainer's Windows machine.
A real signing identity must still be created once on a trusted machine, protected and backed up. Reuse that identity
across releases; do not generate a different production key on every workflow run. Keep the public key available to
Sonatype as described above. The CI workflow does not generate or publish a key.

### Configure the protected environment

In repository **Settings > Environments**, create **`maven-central`**:

1. Set a required reviewer and restrict deployment branches to **`main`**. If there is only one maintainer, allowing that
   maintainer to approve their own manual run is necessary; preventing self-review would require a second reviewer.
2. Add the following **environment secrets**, rather than putting credentials in the workflow or ordinary verification:

   | Secret | Value |
   | --- | --- |
   | `MAVEN_GPG_KEY` | ASCII-armored, passphrase-protected private signing key |
   | `MAVEN_GPG_PASSPHRASE` | Its passphrase |
   | `MAVEN_GPG_KEY_FINGERPRINT` | Full public fingerprint of the selected signing key |
   | `CENTRAL_USERNAME` | Sonatype user-token username |
   | `CENTRAL_PASSWORD` | Sonatype user-token password |

   The first three are required for signing. The Portal pair is needed only when upload is selected. Environment review
   and branch restrictions must be configured by the maintainer: referencing an environment in YAML does not configure
   its protection rules. Never run this workflow with an unprotected environment or repository-level publishing secrets.

To transfer an existing private key to the secret, export it outside the repository. For example in PowerShell:

```powershell
$keyFile = Join-Path $env:TEMP 'coolify4j-signing-key.asc'
gpg --armor --export-secret-keys YOUR_FULL_FINGERPRINT | Set-Content -LiteralPath $keyFile -Encoding ascii
```

Replace the fingerprint, confirm the export succeeded, and paste the full armored contents into the GitHub secret input.
Do not send the exported file or passphrase through chat, commit them or include them in build artifacts. Remove the
temporary export after saving the secret; preserve the protected original and secure backup. The workflow reads key and
passphrase only as environment variables in the signing step, uses no GPG agent, and exposes Portal credentials only to
the optional upload step. It does not cache or upload the private key.

### Dispatch an approved release

The workflow becomes available in **Actions > Prepare Maven Central release > Run workflow** after the approved
promotion puts it on the default `main` branch. Before dispatch, the exact main commit must already have the approved
`vVERSION` tag, and the parent, SDK, consumer and SCM tag metadata must match the requested version.
Creating/pushing that real tag still needs explicit maintainer authorization. Neither workflow creates tags/releases.

Select **main**, explicitly enter the new approved non-snapshot candidate version matching the promoted POMs and tag,
and choose:

- **Upload unchecked**: verify Java 17/21, approve the environment job, sign and save the ZIP as a GitHub Actions artifact
  for seven days. No upload to Sonatype occurs. Download the artifact and inspect its contained Central bundle.
- **Upload checked**, only after authorization: verify, approve, sign and send for Sonatype validation, waiting for
  **VALIDATED**. `autoPublish=false` keeps the final **Publish** action manual in Sonatype.

The first job and signing job both verify main/version/coordinates/tag/commit and publication settings. Invalid input,
missing tags, moved tags or mismatched POMs fail before signing commands. Test cases use only disposable Git fixtures;
ordinary pull requests do not need secrets or real project tags. Use the same candidate commit throughout the release.
Do not dispatch a duplicate upload to retry an uncertain result; inspect the existing Portal deployment first.

The reusable [Verify workflow](../../.github/workflows/verify.yml) and
[manual release workflow](../../.github/workflows/release.yml) use pinned actions and read-only repository permissions.
This repository does not configure environments or secret values automatically. Signed workflow execution and Portal
access must be validated by the maintainer after configuration; unsigned verification alone does not exercise them.

See [GitHub environment protection](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments)
and the [Maven GPG signer options](https://maven.apache.org/plugins/maven-gpg-plugin/sign-mojo.html).

## Validate an isolated Coolify version

No real Coolify release is currently claimed compatible. Before advertising a tested version, use a dedicated isolated
instance with valid HTTPS, disposable resources and a dedicated token. Record the exact Coolify version/commit, SDK
commit, Java version, operations exercised, expected/actual outcomes and cleanup results without tokens or bodies.

Start with authorized read-only operations such as project/application listing and resource lookup. Confirm response
decoding, empty results and permission failures with appropriate tokens. Authorize writes separately and test only
disposable resources. Creation, deployment, preview deletion, storage writes and backup archive removal can have remote
side effects; do not run a blanket CRUD script or use production infrastructure. Async acknowledgements are not proof
of completed deployment, backup or cleanup. Record incomplete operations rather than reporting success.

Update [the tested-version inventory](../api/supported-endpoints.md#validation-matrix) with evidence before the release.
If validation remains incomplete, explicitly retain that limitation in the alpha release notes. This repository does
not yet include an automated real-instance suite, and local WireMock tests cannot establish runtime compatibility.

## Promote and publish only with explicit maintainer approval

1. Finish review of the preparation PR against `development`. Confirm green Java 17/21 CI and the consumer check.
2. Review public API, dependency licenses, known limitations and the exact tested Coolify version or untested status.
   Keep alpha expectations explicit. Finalize the changelog with the actual publication date only when releasing.
3. Open and approve a separate promotion PR from `development` to `main`. Freeze the release commit; confirm parent,
   SDK and consumer versions match the agreed non-snapshot candidate, and SCM references its planned `vVERSION` tag.
4. On the approved main commit, create/push the agreed tag only after authorization. Run verification and signed bundle
   creation locally or through the manual GitHub workflow with upload unchecked. Keep GitHub release creation separately
   authorized; neither Maven nor these workflows create tags or releases automatically.
5. Obtain explicit authorization to upload. Select upload in the manual workflow, or run locally with the verified
   namespace, real signing key and external token configured:

   ```shell
   mvn -Prelease "-Dcentral.skipUpload=false" clean deploy
   ```

   Do not set `gpg.skip=true`. The command uploads for validation and waits for **VALIDATED**. `autoPublish=false`
   prevents this command from making the version publicly available automatically.
6. Inspect the deployment in the Portal, review all coordinates, files and validation results, then use **Publish** only
   with final authorization. Upload may also be performed manually through the Portal using the reviewed local ZIP;
   choose one upload method and avoid duplicate submissions.
7. Verify resolution from Maven Central using the [standalone consumer and an empty cache](../../build-tools/consumer-smoke/README.md),
   explicitly selecting the published version when the consumer POM has already moved to a development snapshot.
   Use a checkout of the matching release tag if the development consumer already references newer SDK APIs.
   Check source/Javadoc downloads, update README installation instructions and SECURITY supported versions, and record the
   publication in the changelog. A separate development task should then move all matching versions to the next snapshot.
   Add the new published version to the [Javadoc inventory](../../build-tools/javadoc/versions.json) and follow the
   [Pages publishing guide](javadoc-pages.md) for a separately authorized documentation deployment.

Before public publication, an unpublished Portal deployment can be dropped and rebuilt. Once published, Central
components are [immutable](https://central.sonatype.org/publish/requirements/immutability/): fix defects in a new version.
Do not promise deletion or replacement of an existing release. A failed upload is not permission to bypass validation,
disable signing or automatically retry publication without inspecting the Portal state.

## References

- [Central requirements](https://central.sonatype.org/publish/requirements/)
- [Maven publishing plugin and local-only bundles](https://central.sonatype.org/publish/publish-portal-maven/)
- [Portal token generation](https://central.sonatype.org/publish/generate-portal-token/)
- [Implementation decision](../adr/0010-first-release-publishing.md)
