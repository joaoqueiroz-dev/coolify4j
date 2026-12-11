package dev.joaoqueiroz.coolify4j.resource.database.backup;

/**
 * Explicit S3 deletion choice. The API still deletes execution records and attempts
 * local archive deletion when the server is functional, even when deleteS3 is false.
 *
 * @param deleteS3 delete S3 copies as well as the API's mandatory local cleanup
 */
public record DeleteDatabaseBackupOptions(boolean deleteS3) {
}
