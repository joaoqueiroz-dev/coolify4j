# HTTP error diagnostics

Structured diagnostics are available in development `0.1.0-alpha.4-SNAPSHOT`, not published alpha.3.
Every resource uses the shared transport; no endpoint-specific error decoder or additional request is needed.

## Public contract

An unexpected status still throws `CoolifyApiException`, including unexpected success codes and redirects.

- `statusCode()` is the authoritative received HTTP status.
- `getMessage()`, `getLocalizedMessage()`, `toString()` and stack traces remain generic, containing only the status.
- `apiMessage()` returns the remote string `message`, or null when unavailable.
- `validationErrors()` returns an immutable `Map<String, List<String>>`, empty when unavailable. Field keys and message
  order are preserved. A single string value becomes a one-element list; string arrays remain lists.
- The existing `CoolifyApiException(int)` constructor remains available and has no remote details.
- The additional constructor accepts status, optional API message and a map that is defensively copied, including lists.
- Remote diagnostics are transient: Java serialization preserves status and generic exception text, not the remote
  message or field errors. Their accessors return null/empty after deserialization.

For example, a consumer can inspect one known validation field without logging remote text:

```java
import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;

try {
    client.databases().create(request);
} catch (CoolifyApiException exception) {
    int status = exception.statusCode();
    String remoteMessage = exception.apiMessage();
    List<String> databaseNameErrors = exception.validationErrors().getOrDefault("postgres_db", List.of());
    // Review remoteMessage and databaseNameErrors before presentation in an authorized UI.
    // Keep remote text out of logs, telemetry and generic exception reporting.
}
```

## Sensitive and untrusted content

Servers can echo submitted values in messages and even field keys. These accessors do not sanitize or guarantee
secret-free text. Explicit access transfers responsibility for safe handling to the caller. Use the HTTP status for
control flow; do not interpret human-readable text as success, idempotency or permission to repeat a write.
Do not blindly render remote HTML/ANSI/control characters or include details in error-reporting services.

Only structured message/error strings are retained. Raw bodies, headers, tokens from request configuration and parser
causes are never attached to this exception. In-memory strings are not securely erased. This does not prevent a server
from echoing a token in a selected message; treat all retained remote text as potentially sensitive.

## Best-effort decoding

Only responses labeled `application/json` or an `application/*+json` media type are inspected; parameters and case are
handled consistently with success responses. The root must be an object, `message` must be a string, and `errors` must
be an object whose supported values are strings or arrays containing only strings. Unknown properties, incompatible
fields and unsupported error shapes are ignored; values are never coerced or flattened. An empty error list is preserved.

Empty, malformed, trailing-token or non-object JSON, missing/non-JSON content types and bodies larger than **64 KiB**
yield status-only failures. Unsupported individual fields do not discard other supported fields. Diagnostic parsing
does not replace the HTTP exception with a serialization exception and retains no parsing cause. Missing details are
not evidence that the request was valid. The limit bounds diagnostic parsing/retention, not the existing HTTP response
buffering: response bytes are still buffered by Java HttpClient.

No SDK retries, additional reads or state changes are introduced. A write can have uncertain or partial effects even
when the server returns an error; inspect the resource state through separately authorized operations.

## Contract references and verification

Reviewed on 2026-12-12 against the [official error guide](https://coolify.io/docs/api/errors), which documents top-level
`message` and field-keyed `errors` arrays, and the fixed
[Coolify v4.7.10 database controller](https://github.com/coollabsio/coolify/blob/v4.7.10/app/Http/Controllers/Api/DatabasesController.php),
which also returns individual field errors as strings. Laravel-generated and controller-generated errors can differ;
this SDK deliberately supports only those selected fields instead of exposing a generic response map.

Local HTTPS tests cover GET/POST/PATCH/PUT/DELETE, unexpected statuses, string/list errors, Unicode, malformed and
incompatible shapes, size limits, immutable snapshots, generic exception output, and Java serialization. These are
mock contract checks. The maintainer reports a database-creation 422 on production v4.7.10; the precise cause remains
unconfirmed. No production operation or version-specific compatibility validation is performed by this feature.

See [ADR 0017](../adr/0017-http-error-diagnostics.md) for the proposed diagnostic policy.
