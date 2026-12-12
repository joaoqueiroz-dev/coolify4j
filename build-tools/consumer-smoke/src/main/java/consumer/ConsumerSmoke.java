package consumer;

import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.CoolifyClient;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationLogOptions;
import dev.joaoqueiroz.coolify4j.resource.application.destination.AddApplicationDestinationRequest;
import dev.joaoqueiroz.coolify4j.resource.application.preview.CreatePreviewRequest;
import dev.joaoqueiroz.coolify4j.resource.database.CreateDatabaseRequest;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseEngine;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseLogOptions;
import dev.joaoqueiroz.coolify4j.resource.database.PostgresqlConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupRequest;
import dev.joaoqueiroz.coolify4j.resource.deployment.Deployment;
import dev.joaoqueiroz.coolify4j.resource.log.LogLines;
import dev.joaoqueiroz.coolify4j.resource.log.RuntimeLogs;
import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceRequest;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariableRequest;
import dev.joaoqueiroz.coolify4j.resource.team.UpdateTeamRequest;

/**
 * Checks the installed SDK and its transitive runtime dependencies outside the SDK reactor.
 */
public final class ConsumerSmoke {
    private ConsumerSmoke() {
    }

    /**
     * Creates local contracts only; no operation contacts a Coolify instance.
     *
     * @param arguments unused
     */
    public static void main(String[] arguments) {
        CoolifyClient client = CoolifyClient.builder()
                .baseUrl("https://coolify.example.com")
                .apiToken("local-smoke-placeholder")
                .build();

        if (client.projects() == null || client.applications().previews() == null
                || client.applications().tags() == null || client.applications().destinations() == null
                || client.teams() == null || client.databases() == null || client.databases().backups() == null
                || client.services() == null || client.services().environmentVariables() == null
                || client.resources() == null) {
            throw new IllegalStateException("Public resource contracts were not available to the consumer.");
        }

        CreatePreviewRequest preview = CreatePreviewRequest.builder(42).instantDeploy(false).build();
        AddApplicationDestinationRequest destination = new AddApplicationDestinationRequest("existing-destination");
        UpdateTeamRequest teamUpdate = new UpdateTeamRequest(false);
        CreateDatabaseRequest database = CreateDatabaseRequest.builder(PostgresqlConfiguration.builder().build())
                .projectUuid("project").serverUuid("server").environmentName("production").build();
        DatabaseBackupRequest backup = DatabaseBackupRequest.builder().frequency("daily").backupNow(false).build();
        CreateServiceRequest service = CreateServiceRequest.oneClick("n8n").projectUuid("project")
                .serverUuid("server").environmentName("production").build();
        ServiceEnvironmentVariableRequest variable = ServiceEnvironmentVariableRequest.builder("EXAMPLE")
                .value(null).build();
        if (preview.pullRequestId() != 42 || !destination.destinationUuid().equals("existing-destination")
                || teamUpdate.buildServerFallbackEnabled()
                || database.configuration().engine() != DatabaseEngine.POSTGRESQL
                || Boolean.TRUE.equals(database.instantDeploy()) || Boolean.TRUE.equals(backup.backupNow())
                || service.instantDeploy() || !"n8n".equals(service.type()) || !variable.hasValue()
                || variable.value() != null) {
            throw new IllegalStateException("Public request contracts were not available to the consumer.");
        }

        Deployment legacyDeployment = new Deployment(1L, "deployment", "queued", null, 2L, "application");
        ApplicationLogOptions applicationLogs = ApplicationLogOptions.defaults();
        DatabaseLogOptions databaseLogs = new DatabaseLogOptions(LogLines.all(), true);
        RuntimeLogs logSnapshot = new RuntimeLogs("local-consumer-output");
        if (legacyDeployment.logs() != null || legacyDeployment.createdAt() != null
                || applicationLogs.lines().count() != 100 || !databaseLogs.lines().isAll()
                || !"local-consumer-output".equals(logSnapshot.logs())) {
            throw new IllegalStateException("Observability contracts were not available to the consumer.");
        }
        CoolifyApiException failure = new CoolifyApiException(422, "Validation failed.",
                Map.of("name", List.of("The name is invalid.")));
        if (failure.statusCode() != 422 || !"Validation failed.".equals(failure.apiMessage())
                || !failure.validationErrors().containsKey("name")
                || !"Coolify returned HTTP status 422.".equals(failure.getMessage())) {
            throw new IllegalStateException("Structured error contracts were not available to the consumer.");
        }
        System.out.println("Standalone SDK consumer passed without contacting Coolify.");
    }
}
