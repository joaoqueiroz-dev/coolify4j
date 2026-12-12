# Versioned Javadoc on GitHub Pages

The `Publish Javadoc` workflow prepares a browsable documentation site from the SDK Javadoc JARs already published
to Maven Central. Each release has its own directory, for example `0.1.0-alpha.2/index.html`. The root index links to
every documented version and highlights the version selected when dispatching the workflow.

The expected default site URL is <https://joaoqueiroz-dev.github.io/coolify4j/>. Initial activation and deployment are pending.
The actual URL is reported by the deployment after the maintainer enables Pages and runs the workflow.

## Version inventory and local preview

Add published release versions to [versions.json](../../build-tools/javadoc/versions.json), retaining earlier entries.
Only include versions whose Javadoc JAR and SHA-256 checksum are publicly available on Maven Central. Snapshot versions
are rejected. Keep the manual workflow's default version current when preparing a new documented release.

Run with PowerShell 7, from the repository root:

```powershell
./build-tools/javadoc/test-build-site.ps1
./build-tools/javadoc/build-site.ps1 -Version 0.1.0-alpha.3 -OutputPath ./target/javadoc-preview
```

Open `target/javadoc-preview/index.html` in a browser. Choose a fresh output directory for another build; the script
does not overwrite existing previews. Building requires public HTTPS access to Maven Central. No Java installation,
Maven credentials, signing key, SDK compilation or Coolify instance is required.

Every build reconstructs **all** versions in the manifest. GitHub Pages deployments replace the entire site, so keeping
old entries is necessary to retain their URLs. The manual version input selects the featured link; it must already be
present in the manifest. Published HTML remains exactly the documentation shipped in each release.

The builder verifies SHA-256 integrity against Central, rejects symbolic links and excessive expanded archive sizes,
and uses .NET extraction to reject paths escaping the version directory. It requires both `index.html` and the public
`CoolifyClient.html` entry point. Checksum matching is not independent cryptographic signature verification.
An unavailable artifact, invalid checksum or extraction error fails the build before deployment. No partial site is
uploaded. CI runs isolated fixture checks and builds the real published site without deploying it.

## One-time maintainer setup

After the approved work is merged into `development` and separately promoted to `main`:

1. In repository **Settings > Pages**, choose **GitHub Actions** as the build and deployment source.
2. Configure the **github-pages** environment to allow deployments only from `main`. Add a required reviewer if desired.
   Keep this environment separate from `maven-central`; Javadoc publication uses no Sonatype or GPG secrets.
3. In **Actions > Publish Javadoc > Run workflow**, select **main**, enter `0.1.0-alpha.3`, and run the workflow.
4. Approve the environment deployment if a reviewer is configured. Check the reported site URL, its version index,
   `CoolifyClient` documentation, stylesheet and navigation/search links.

Preparation does not change Pages settings, environment protection, DNS or deployments. Enablement and the initial
deployment require maintainer authorization. No custom domain is required. The workflow reads existing Pages settings
with automatic enablement disabled, and uses only the standard `GITHUB_TOKEN` and Pages OIDC mechanism.

The workflow accepts manual dispatch only and skips jobs on branches other than `main`. Build jobs have repository read
access; only the deployment job has `pages: write` and `id-token: write`. Concurrent deployments are serialized.
There is no `gh-pages` branch and generated HTML is not committed to the repository.

## Updating or recovering the site

For a newly published SDK version, add its version to the manifest through the normal PR workflow, verify the build,
promote to `main`, and dispatch `Publish Javadoc` with that version. Retain previous versions in the manifest.
If deployment fails, inspect the run before retrying. An earlier live site is retained when the build fails.
To feature an older documented release, dispatch the workflow selecting that version; all listed versions remain present.
If the manifest needs correction, use a new reviewed PR rather than modifying a published Maven artifact or moving tags.

See the [release guide](releases.md) for Maven Central publication and the
[GitHub Pages workflow documentation](https://docs.github.com/en/pages/getting-started-with-github-pages/using-custom-workflows-with-github-pages)
for repository setup and deployment permissions.
