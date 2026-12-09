# First release and Maven Central publishing

The prepared candidate is `dev.joaoqueiroz.coolify4j:coolify4j-sdk:0.1.0-alpha.1`, targeting Java 17.
It has not been published. The parent `dev.joaoqueiroz.coolify4j:coolify4j:0.1.0-alpha.1` POM must be published in
the same bundle so consumers can resolve inherited dependency versions and metadata. The planned SCM tag is
`v0.1.0-alpha.1`; preparing its POM reference does not create that tag.

This guide separates local preparation, upload for validation and irreversible public publication. A work PR or merge
does not authorize uploading, creating tags/releases, changing DNS or operating real infrastructure. The maintainer
performs or explicitly authorizes those steps. CI has no publishing credentials and never runs `deploy`.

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
An optional `"-Dgpg.keyname=YOUR_FULL_FINGERPRINT"` selects the signing identity without disclosing a secret.

The release profile enables GPG best-practice checks. See [Sonatype's GPG guide](https://central.sonatype.org/publish/requirements/gpg/)
and the [Maven GPG plugin](https://maven.apache.org/plugins/maven-gpg-plugin/usage.html).

## Verify the candidate locally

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
   SDK and consumer versions match `0.1.0-alpha.1`, and SCM references the planned `v0.1.0-alpha.1` tag.
4. On the approved main commit, rerun local verification and signed bundle creation. Create/push the agreed tag and
   GitHub release only after those actions are authorized; this Maven configuration creates neither automatically.
5. Obtain explicit authorization to upload. With the verified namespace, real signing key and external token configured:

   ```shell
   mvn -Prelease "-Dcentral.skipUpload=false" clean deploy
   ```

   Do not set `gpg.skip=true`. The command uploads for validation and waits for **VALIDATED**. `autoPublish=false`
   prevents this command from making the version publicly available automatically.
6. Inspect the deployment in the Portal, review all coordinates, files and validation results, then use **Publish** only
   with final authorization. Upload may also be performed manually through the Portal using the reviewed local ZIP;
   choose one upload method and avoid duplicate submissions.
7. Verify resolution from Maven Central using the [standalone consumer and an empty cache](../../build-tools/consumer-smoke/README.md).
   Check source/Javadoc downloads, update README installation instructions and SECURITY supported versions, and record the
   publication in the changelog. A separate development task should then move all matching versions to the next snapshot.

Before public publication, an unpublished Portal deployment can be dropped and rebuilt. Once published, Central
components are [immutable](https://central.sonatype.org/publish/requirements/immutability/): fix defects in a new version.
Do not promise deletion or replacement of an existing release. A failed upload is not permission to bypass validation,
disable signing or automatically retry publication without inspecting the Portal state.

## References

- [Central requirements](https://central.sonatype.org/publish/requirements/)
- [Maven publishing plugin and local-only bundles](https://central.sonatype.org/publish/publish-portal-maven/)
- [Portal token generation](https://central.sonatype.org/publish/generate-portal-token/)
- [Implementation decision](../adr/0010-first-release-publishing.md)
