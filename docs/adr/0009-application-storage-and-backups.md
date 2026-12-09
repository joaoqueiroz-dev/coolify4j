# ADR 0009: Application storage and volume backups

- Status: Proposed
- Date: 2026-12-08

## Context

The maintainer approved persistent/file storage list/create/update/delete plus backup scheduling, execution requests and schedule removal. The controller returns distinct volume/file metadata and uses a PATCH-body UUID or legacy numeric ID selector. Backup schedule PUT creates/replaces with different omission rules from a partial update. Removing a schedule also removes its local and S3 archives.

## Proposed design

Expose applications().storages() through the existing resource pattern and shared transport. Keep separate typed volume/file models and requests, with explicit managed-file/directory/host-file creation modes. A small immutable StorageReference encodes exactly one UUID or ID. Preserve content omission versus explicit null, and delegate filesystem resolution, server policy and read-only detection upstream. Do not make implicit preflight reads or access local paths.

Use one immutable schedule replacement builder with typed boolean/integer/BigDecimal values and snapshotted destination lists. Validate unambiguous required fields/ranges and destination combinations locally; cron interpretation, S3 availability and credential policy remain authoritative upstream. Preserve unknown response storage types as strings. The shared transport gains only the concrete JSON PUT decoder accepting 200/201.

Name schedule deletion deleteBackupScheduleAndArchives so the public operation accurately describes the unavoidable archive deletion. Do not invent a preserve flag or automatically delete schedules before storage deletion. Backup execution returns a schedule UUID and queued message, not an archive or completion result. Redact text representations throughout and require meaningful mutation acknowledgements without fabricating metadata.

## Alternatives and consequences

A generic storage map or one request with all fields would allow invalid combinations and weaken maintenance. Separate public operations add a few types but make supported input clear. Numeric selectors remain supported without conflating them with path UUIDs. Explicit method names and documentation expose destructive effects without adding hypothetical confirmation flags absent from the API.

Remote file writes, archive cleanup and jobs can fail after state changes. No automatic retry, transaction/rollback, polling, restore, cross-resource backup module or new dependency is introduced. Local HTTPS tests validate SDK contracts only; no running Coolify release or infrastructure operation is tested.
