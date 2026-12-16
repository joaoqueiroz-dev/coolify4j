# ADR 0018: Opt-in local Coolify validation lab

- Status: Proposed
- Date: 2026-12-16
- Decision owner: project maintainer
- Scope approval: the maintainer requested creating a local instance solely for validation. This record proposes the
  reproducible Docker Desktop setup and records the boundary of the initial read checks.

## Context and decision

Mock tests cannot establish compatibility with a running Coolify release. The maintainer uses production v4.7.10 and
reported a database-creation 422. The local machine has Docker Desktop and existing PostgreSQL/Redis workloads.

Provide a standalone Compose lab under build-tools/local-coolify, pinning Coolify v4.7.10 and supporting images by digest.
Use a separate SSH target with Docker-in-Docker instead of exposing the Desktop Docker socket to Coolify. Keep all
host ports on loopback, use named project volumes, disable auto-update, and generate ignored local-only credentials.
The privileged target separates Docker data/operations, but is not a separate VM security boundary.

Provide local HTTPS through Caddy's private CA and a generated JVM-process trust store based on the selected JDK's
public roots. Do not disable TLS verification, change system/JDK trust, configure production hosts or expose credentials.
Add an explicitly invoked, loopback-restricted read main to the existing standalone consumer; ordinary builds remain
offline and no new SDK module or runtime dependency is introduced.

## Alternatives and trade-offs

- Dedicated Linux VM: stronger isolation and closer to a standard Coolify host, but additional provisioning on Windows.
- Shared Desktop Docker socket: simpler, but lets a test operation affect the user's existing containers and networks.
- Upstream development stack: useful for Coolify contributors, but adds source builds/dev services and shares the host daemon.

The lab stores local secrets in ignored runtime files/volumes, not a production secret manager. Docker daemon and
application state persist; there is no automatic destructive reset. Full write/lifecycle compatibility requires an
explicit disposable-resource scope. An available dashboard and three reads do not establish coverage of every engine.

## Verification

Record actual operations and platform versions in the lab README and endpoint validation matrix. Initial scope is
health, authenticated project/server/inventory reads with Java 17/21 and verified HTTPS, SSH connectivity to the dedicated
daemon, preserved credentials on restart, Compose validation and script syntax checks. Keep production's 422 diagnosis
separate from this evidence.
