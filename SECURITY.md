# Security policy

## Supported versions

Coolify4j has no published releases. The `0.1.0-alpha.2` candidate is under development and is not a production-ready SDK.
The intended first release is experimental: its public API may change and no production compatibility is promised.
Support status and any verified Coolify versions will be recorded when a release is actually published.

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
