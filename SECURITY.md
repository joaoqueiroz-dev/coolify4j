# Security policy

## Supported versions

The latest published version is `0.1.0-alpha.3`. Vulnerability reports for this experimental alpha are welcome through
the private channels described below. The public API may change, and no production compatibility is promised.
The maintainer reports local real-instance testing; exact version and operation evidence remain pending. No
version-specific compatibility is declared. See the [validation matrix](docs/api/supported-endpoints.md#validation-matrix).

Security fixes may require upgrading to a newer release rather than receiving a patch to an older alpha.
Published Maven Central artifacts are not replaced.

## Reporting a vulnerability

Do not disclose vulnerabilities, credentials, or exploit details in public issues or pull requests.

Use GitHub's private reporting feature from [Security Advisories](https://github.com/joaoqueiroz-dev/coolify4j/security/advisories) if the **Report a vulnerability** button is available. Private reporting depends on repository settings and has not been verified as enabled.

If the button is unavailable, contact the maintainer through a private channel listed on their [GitHub profile](https://github.com/joaoqueiroz-dev) to request a secure reporting channel before sharing details. If no private channel is listed, do not post sensitive details publicly; this repository does not yet provide a verified fallback reporting address.

Include through the private channel:

- Affected version or commit.
- Description and impact.
- Minimal reproduction using an isolated environment.
- A redacted proof of concept, if applicable.
- Suggested mitigations, if known.

Never include real tokens, production secrets, or unredacted infrastructure data. Response and remediation timelines depend on maintainer availability; there is no guaranteed service-level agreement.

## Development precautions

Use isolated environments and dedicated credentials for optional real API tests. Do not disable TLS validation or commit secrets. Report vulnerabilities in Coolify itself through the upstream project's security process.
