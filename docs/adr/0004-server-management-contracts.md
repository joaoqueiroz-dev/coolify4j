# ADR 0004: Core server management contracts

- Status: Proposed
- Date: 2026-12-07
- Decision owner: project maintainer
- Approved scope: core server list/get/create/update/delete, typed models, explicit deletion options, one PR with local tests. Detailed policies below remain reviewable.

## Context

Server management has broader operational effects than projects/environments. The inspected update controller returns uuid despite OpenAPI describing Server. Deletion accepts query flags affecting resources, SSH keys, and cloud instances. Request fields include heterogeneous strings, integers, booleans, and finite role/proxy values.

## Proposed decision

Expose Server metadata only (id, uuid, name, description, ip, port, user), ignoring sensitive nested settings and resources. Return separate uuid-only create/update acknowledgements and a message acknowledgement for delete, following controller evidence rather than fabricating fields. Do not perform extra GET requests.

Use typed immutable create/update builders and ServerRole/ProxyType request enums. Include modern core endpoint fields; exclude deprecated is_build_server and prefer server_role. Update tracks presence separately from nullable value. Delegate detailed server validation and field-specific null interpretation. Explicit typed accessors form the public contract; temporary fixed-key JSON maps are internal encoding details, not public generic models.

Share existing transport, authentication, JSON codec, and errors. Extend ApiUri for separately encoded query keys and values, preserving the origin and already encoded path. Do not add transport plugins or dependencies.

Use DeleteServerOptions with all SDK defaults false, including remove_resources_from_server (upstream defaults this to true). Send all flags explicitly. Provide delete(uuid) as a convenience for those defaults, with documentation that deletion is still real and may affect records, links, or remote jobs. Expose force/provider/key/physical-removal choices without silently orchestrating cleanup or retrying.

## Alternatives

- Public generic field maps: shorter code, but loses compile-time field names/types and IDE discovery.
- Generic tri-state wrappers: reduces repeated presence methods but broadens public concepts before needed.
- Complete nested Server settings models: exposes sensitive and evolving fields without an approved contract.
- Follow OpenAPI's full update response: misleading because actual controller returns uuid only.
- Use upstream delete defaults implicitly: less query code but hides physical-cleanup behavior from consumers.

## Positive consequences

Consistent typed resource API, shared execution policies, explicit destructive choices, testable query encoding, no new dependencies, and no invented job-completion or compatibility guarantees.

## Negative consequences and trade-offs

More builder/accessor code for a broad endpoint. Null handling remains server-defined rather than universally clearing fields. Request enums need SDK updates for future new outgoing values. Conservative physical-removal default differs from upstream and must remain visible in docs. Registration, proxy changes, validation, and deletion can trigger asynchronous or partial remote effects; acknowledgements cannot prove completion.

## Evidence and limits

See [server inventory](../api/supported-endpoints.md#server-contract-reference), fixed source revision 41fe331f8cfd26540eb6aaa0d3128458974380c1, and local HTTPS tests. Team/provider/role constraints remain server-side. No real infrastructure requests or writes are authorized by these tests. Broader server subresources are outside this PR.
