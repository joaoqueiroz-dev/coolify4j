package dev.joaoqueiroz.coolify4j.resource.database.backup;

import java.util.List;

/**
 * Immutable execution-list envelope; not an automatic paginator or completion monitor.
 *
 * @param executions required immutable execution metadata
 */
public record DatabaseBackupExecutions(List<DatabaseBackupExecution> executions) {
    /**
     * Requires the actual response array rather than substituting an empty result.
     *
     * @param executions required array without null elements
     */
    public DatabaseBackupExecutions {
        if (executions == null || executions.stream().anyMatch(value -> value == null)) {
            throw new IllegalArgumentException("The backup execution array is required without null entries.");
        }
        executions = List.copyOf(executions);
    }

    @Override
    public String toString() {
        return "DatabaseBackupExecutions[content=redacted]";
    }
}
