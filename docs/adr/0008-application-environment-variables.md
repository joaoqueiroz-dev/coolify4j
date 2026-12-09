# ADR 0008: Application environment-variable operations

- Status: Proposed
- Date: 2026-12-08

## Context

The maintainer approved list, create/update/delete and bulk upsert of application variables in one PR. The controller selects updates by key plus preview, while deletion uses an application-owned variable UUID. Bulk entries are applied sequentially without a transaction across the whole batch. Sensitive values may be redacted, and shown-once locks are permanent.

## Proposed design

Expose application-scoped operations through applications().environmentVariables(), sharing ApiTransport. Use immutable typed metadata and a reusable request item for create/update/bulk. Key is required; preview defaults false and is sent explicitly. Track value/comment presence separately from null. Optional boolean flags use nullable immutable holders and primitive builder arguments, preserving omission versus false without permitting an explicit null flag. Redact every text representation, retaining potentially sensitive data only in explicit accessors.

This avoids near-identical request classes while leaving creation defaults and update behavior to the server. The alternative of updating by variable UUID would invent a contract unsupported by the route. Do not normalize keys or resolve shared references locally. Keep hidden response values null.

Add a shared PATCH-list decoder for the actual 201 bulk array response. Snapshot the input list and preserve order/duplicates in one request. Do not split, retry or claim transactional success. Require meaningful UUID acknowledgements on create/update and bulk entries, and a message on delete, without follow-up reads.

## Consequences

The caller must distinguish regular and preview variables and protect explicit getter values. A regular creation can create a preview copy upstream. Shown-once false does not unlock an existing lock. Changes do not imply deployed container updates; no SDK deployment orchestration is added. Earlier bulk entries can persist before later validation or transport failure. No new dependency or real infrastructure operation is introduced, and local HTTPS tests do not prove compatibility with a running Coolify version.
