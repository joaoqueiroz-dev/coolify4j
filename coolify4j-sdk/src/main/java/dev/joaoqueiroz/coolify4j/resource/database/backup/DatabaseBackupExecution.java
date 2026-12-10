package dev.joaoqueiroz.coolify4j.resource.database.backup;

/**
 * Immutable execution metadata. Fields can be missing, null or permission-redacted.
 * Dates and status retain their server values. File paths and messages may be sensitive.
 *
 * @param uuid                nullable server-reported uuid
 * @param filename            nullable server-reported filename
 * @param size                nullable server-reported size
 * @param createdAt           nullable server-reported createdAt
 * @param finishedAt          nullable server-reported finishedAt
 * @param message             nullable server-reported message
 * @param status              nullable server-reported status
 * @param databaseName        nullable server-reported databaseName
 * @param localStorageDeleted nullable server-reported localStorageDeleted
 * @param s3StorageDeleted    nullable server-reported s3StorageDeleted
 * @param s3Uploaded          nullable server-reported s3Uploaded
 */
public record DatabaseBackupExecution(String uuid, String filename, Long size, String createdAt, String finishedAt,
                                      String message, String status, String databaseName, Boolean localStorageDeleted,
                                      Boolean s3StorageDeleted, Boolean s3Uploaded) {
    @Override
    public String toString() {
        return "DatabaseBackupExecution[content=redacted]";
    }
}
