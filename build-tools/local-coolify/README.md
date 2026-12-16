# Isolated local Coolify validation lab

This optional lab runs Coolify **v4.7.10** on Windows Docker Desktop's **desktop-linux** context. It is not an SDK module
or a production installer. Ordinary Maven/consumer verification never starts Docker or contacts this instance.

The Compose project is `coolify4j-validation`. Coolify, PostgreSQL, Redis, Caddy and a dedicated SSH/Docker target use
project-owned containers and named volumes. No Docker Desktop host socket, existing database or production server is
mounted or registered. The SSH target uses a separate Docker daemon, with persistent client/host keys. It is a privileged
Docker-in-Docker container, providing separate Docker state rather than a virtual-machine security boundary. Use only
trusted disposable workloads; a dedicated Linux VM is the alternative when a stronger boundary is needed.

Images are pinned by version and digest. The target adds the current Alpine SSH packages during its build. Coolify
auto-update is disabled. Internal PostgreSQL/Redis/SSH/Docker ports are not published on the host.

## Start and access

Requirements: PowerShell 7, running Docker Desktop with Linux containers, Docker Compose, free localhost ports 18080
and 18443, and enough memory/disk for Coolify and disposable workloads. The upstream baseline is 2 CPUs, 2 GB memory
and 10 GB disk; keep extra capacity for test images. No WSL distribution or system-wide installation is modified.

From the repository root:

```powershell
./build-tools/local-coolify/lab.ps1 -Action Start
./build-tools/local-coolify/lab.ps1 -Action Status
```

- Dashboard: <http://127.0.0.1:18080> (loopback only).
- SDK base URL: `https://localhost:18443` (the SDK normalizes its `/api/v1` path).
- Login email: `lab-owner@example.test`.
- Generated login password and installation secrets: `.state/.env`, next to this README.
- Dedicated API token and project/environment UUIDs: `.state/client.env`.

Open the credential files privately in your editor. Do not paste their contents into chat, commit them or upload them
as build artifacts. `.state/` is ignored by Git and excluded from the Docker build context. Do not print resolved
`docker compose config`, environment dumps or logs containing credentials. `config --quiet` validates without rendering
the resolved secrets. Runtime files inherit local filesystem access controls; protect the checkout accordingly.

The bootstrap creates a local owner, disables public registration, enables this instance's API, and creates the
`coolify4j-validation` project with a `validation` environment. The token is scoped to the local root team with explicit
read/write/deploy/delete/sensitive-read abilities. Production tokens are never needed. Start preserves existing secrets,
token and volumes. It may rebuild/recreate lab containers, but never deletes volumes.

## HTTPS for the SDK

Caddy issues a local certificate for `localhost`. TLS verification remains enabled. The CA is not installed into Windows
or a shared JDK trust store. Prepare a generated process-scoped trust store using your JDK directory:

```powershell
./build-tools/local-coolify/lab.ps1 -Action Trust -JavaHome $env:JAVA_HOME
```

This rebuilds `.state/java-truststore.p12` from that JDK's public CA store, then imports the lab CA. The store contains
public certificates and uses the standard password `changeit`; it contains no private signing key or API token.
Re-run Trust after replacing the lab's Caddy CA volume. Browser trust is independent; use the loopback HTTP dashboard
for local administration, or explicitly configure certificate trust in the client you intend to test.

## Explicit SDK read check

Install the current SDK/parent into a local Maven repository first (`mvn install` from the root). Then:

```powershell
./build-tools/local-coolify/test-sdk.ps1 -JavaHome $env:JAVA_HOME
```

If Maven is not on PATH or you use a separate repository:

```powershell
./build-tools/local-coolify/test-sdk.ps1 -Maven 'C:/path/to/mvn.cmd' -JavaHome 'C:/path/to/jdk-17' `
    -LocalRepository 'C:/path/to/maven-cache'
```

This explicitly invokes `consumer.LocalCoolifySmoke` from the existing standalone consumer, passing the generated
client file through the process environment and a local trust store through JVM options. It reads only project lists,
server lists and unified inventory, outputs counts, and refuses every configured base URL except the fixed HTTPS
loopback URL. The helper restores the caller's process environment on completion. No automatic database/service CRUD,
deployment, backup deletion or cleanup is performed. The usual consumer main remains offline.

Boreal is a separate project/process: these scripts neither change its dependency nor configure the IDE's certificate
trust. Use a locally installed SDK or an explicitly published version, and configure the IDE process to trust the lab
CA before connecting through HTTPS.

## Stop and state lifecycle

```powershell
./build-tools/local-coolify/lab.ps1 -Action Stop
```

Stop keeps containers, volumes and credentials so Start can resume. Only this Compose project is addressed; existing
Docker Desktop projects remain running. There is no automatic destructive reset. If you intentionally discard the lab,
its database volumes and generated `.state` credentials must be reset together; keeping stale client files after deleting
the database produces invalid tokens. Treat any reset as a separate deliberate action.

## Actual verification

On 2026-12-16, this checkout started v4.7.10 on Docker Desktop 4.84.0 / Linux engine 29.6.2 (amd64), with Docker 29.1.3
inside the SSH target. HTTP health returned 200. SDK `0.1.0-alpha.4-SNAPSHOT` from integrated commit
`fefc58bd20251f284b9a0d8644e9e67414074f4d` successfully read `GET /projects`, `GET /servers` and `GET /resources`
over verified HTTPS on Java 17.0.2 and Microsoft OpenJDK 21.0.12. Results were one project, one server and no workload
resources. Restart preserved the dedicated token. SSH reached the lab daemon. Existing host PostgreSQL/Redis services
were preserved. This is limited real-instance read evidence, not full endpoint/engine/lifecycle compatibility.

The production database-creation 422 is not diagnosed by booting this lab. Authorize and document specific disposable
write/lifecycle cases before extending the smoke check. Do not redirect it at production or a Raspberry Pi.

References: [official installation requirements](https://coolify.io/docs/start-with-self-hosted),
[v4.7.10 production Compose](https://github.com/coollabsio/coolify/blob/v4.7.10/docker-compose.prod.yml),
[production seeder](https://github.com/coollabsio/coolify/blob/v4.7.10/database/seeders/ProductionSeeder.php) and
[root-user seeder](https://github.com/coollabsio/coolify/blob/v4.7.10/database/seeders/RootUserSeeder.php).
