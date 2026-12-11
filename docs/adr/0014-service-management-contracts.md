# ADR 0014: Service creation and environment-variable contracts

- Date: 2026-12-10
- Status: Proposed implementation policy within the approved Services scope
- Decision owner: Maintainer

## Context

Boreal needs service stack inventory, creation, lifecycle controls and environment-variable management. Coolify uses
one creation endpoint for mutually exclusive one-click types and Base64 Compose files. Service variables lack the
preview/runtime/buildtime selectors of application variables and have different creation acknowledgements.

## Decision

Reuse the existing resource interfaces, immutable models, shared ApiTransport and fixed internal payload mapping.
Expose `client.services()` and its `environmentVariables()` accessor. Use two creation-builder factories with a fixed
source, making an invalid type-plus-Compose combination unrepresentable without adding a generic source hierarchy.
Keep the template key open to new upstream templates; do not hard-code a catalog or make discovery requests.
Accept already encoded Compose content consistently with existing SDK configuration inputs.

Default immediate deployment, domain overrides, conditional stop cleanup and restart image pulls to false. Require
explicit deletion options and send all five flags, since upstream defaults can remove volumes/configurations/networks.
Default flags still delete the record and queue service removal; they are not record-only deletion or a dry run.

Use service-specific variable contracts instead of extending application requests with invalid selectors. Preserve
omitted versus explicit-null value/comment fields, explicit false flags, batch order and duplicate keys. Require UUID
acknowledgements from create/update/bulk operations and document the nontransactional upstream batch.
Map top-level stack metadata and permitted Compose text; defer nested sub-resource models to an approved scope.
Redact request, builder, response and variable text representations. No retries, preflight permission reads or polling.

## Alternatives and consequences

- A single creation builder with both source setters allows combinations the server rejects; the two factories avoid it.
- Reusing application variable requests leaks unsupported selectors and gives the wrong creation response shape.
- A generic public map reduces IDE discoverability and exposes unstable protocol details; maps stay internal.
- Omitting cleanup flags would inherit destructive upstream defaults; explicit choices are slightly more verbose.

New upstream fields require a deliberate model/payload/test/inventory change. No new dependencies or transport
extensions are necessary. Boreal adoption through Maven Central follows a separately approved SDK publication.
