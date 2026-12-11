package dev.joaoqueiroz.coolify4j;

import java.math.BigDecimal;
import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.database.ClickhouseConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.CreateDatabaseRequest;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.DeleteDatabaseOptions;
import dev.joaoqueiroz.coolify4j.resource.database.DragonflyConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.KeydbConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.MariadbConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.MongodbConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.MysqlConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.PostgresqlConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.RedisConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.StopDatabaseOptions;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupRequest;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DeleteDatabaseBackupOptions;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.request;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatabasesHttpTest {
    private static final String TOKEN = "42|database-test-secret";
    private static final List<String> OPERATIONS = List.of("list", "get", "create", "start", "stop", "restart",
            "delete", "backupList", "backupCreate", "backupUpdate", "backupRun", "executions", "deleteSchedule",
            "deleteExecution");
    private static LocalHttpsFixture fixture;
    private static WireMockServer server;

    @TempDir
    static Path tlsDirectory;

    @BeforeAll
    static void start() throws Exception {
        fixture = LocalHttpsFixture.start(tlsDirectory);
        server = fixture.server();
    }

    @AfterAll
    static void stop() {
        if (fixture != null) {
            fixture.close();
        }
    }

    @BeforeEach
    void reset() {
        server.resetAll();
    }

    private CoolifyClient client() {
        return client(Duration.ofSeconds(10));
    }

    private CoolifyClient client(Duration timeout) {
        return new CoolifyClient(CoolifyClient.builder().baseUrl(server.baseUrl()).apiToken(TOKEN)
                .requestTimeout(timeout), fixture.httpClient());
    }

    private static CreateDatabaseRequest createRequest(DatabaseConfiguration configuration) {
        return CreateDatabaseRequest.builder(configuration).projectUuid("project").serverUuid("server")
                .environmentUuid("environment").build();
    }

    private static String path(String operation) {
        return switch (operation) {
            case "list" -> "/api/v1/databases";
            case "create" -> "/api/v1/databases/postgresql";
            case "start", "stop", "restart" -> "/api/v1/databases/db/" + operation;
            case "backupList", "backupCreate" -> "/api/v1/databases/db/backups";
            case "backupUpdate", "backupRun", "deleteSchedule" -> "/api/v1/databases/db/backups/schedule";
            case "executions" -> "/api/v1/databases/db/backups/schedule/executions";
            case "deleteExecution" -> "/api/v1/databases/db/backups/schedule/executions/execution";
            default -> "/api/v1/databases/db";
        };
    }

    private static String method(String operation) {
        return switch (operation) {
            case "create", "start", "stop", "restart", "backupCreate" -> "POST";
            case "backupUpdate", "backupRun" -> "PATCH";
            case "delete", "deleteSchedule", "deleteExecution" -> "DELETE";
            default -> "GET";
        };
    }

    private static int status(String operation) {
        return operation.equals("create") || operation.equals("backupCreate") ? 201 : 200;
    }

    private static String response(String operation) {
        return switch (operation) {
            case "list", "backupList" -> "[]";
            case "get", "create" -> "{\"uuid\":\"db\"}";
            case "backupCreate" -> "{\"uuid\":\"schedule\",\"message\":\"Created\"}";
            case "executions" -> "{\"executions\":[]}";
            default -> "{\"message\":\"Accepted\"}";
        };
    }

    private Object invoke(CoolifyClient client, String operation, String uuid) {
        var databases = client.databases();
        var backups = databases.backups();
        return switch (operation) {
            case "list" -> databases.list();
            case "get" -> databases.get(uuid);
            case "create" -> databases.create(createRequest(PostgresqlConfiguration.builder().build()));
            case "start" -> databases.start(uuid);
            case "stop" -> databases.stop(uuid);
            case "restart" -> databases.restart(uuid);
            case "delete" -> databases.delete(uuid, DeleteDatabaseOptions.defaults());
            case "backupList" -> backups.list(uuid);
            case "backupCreate" -> backups.create(uuid, DatabaseBackupRequest.builder().frequency("daily").build());
            case "backupUpdate" ->
                    backups.update(uuid, "schedule", DatabaseBackupRequest.builder().enabled(false).build());
            case "backupRun" -> backups.run(uuid, "schedule");
            case "executions" -> backups.executions(uuid, "schedule");
            case "deleteSchedule" ->
                    backups.deleteScheduleAndArchives(uuid, "schedule", new DeleteDatabaseBackupOptions(false));
            case "deleteExecution" -> backups.deleteExecutionAndArchive(uuid, "schedule", "execution",
                    new DeleteDatabaseBackupOptions(false));
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    private static Stream<String> operations() {
        return OPERATIONS.stream();
    }

    @ParameterizedTest
    @MethodSource("operations")
    void usesExactMethodsPathsAuthenticationAndAcknowledgements(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody(response(operation))));
        CoolifyClient client = client();

        assertThat(invoke(client, operation, "db")).isNotNull();
        assertThat(client.databases()).isSameAs(client.databases());
        assertThat(client.databases().backups()).isSameAs(client.databases().backups());
        server.verify(1, anyRequestedFor(urlPathEqualTo(path(operation)))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN)).withHeader("Accept", equalTo("application" +
                        "/json")));
        if (List.of("create", "backupCreate", "backupUpdate", "backupRun").contains(operation)) {
            assertThat(server.getAllServeEvents().get(0).getRequest().getHeader("Content-Type")).isEqualTo(
                    "application/json");
        } else {
            assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
            assertThat(server.getAllServeEvents().get(0).getRequest().getHeader("Content-Type")).isNull();
        }
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> engines() {
        return Stream.of(
                Arguments.of("postgresql", PostgresqlConfiguration.builder().user("owner").password("secret")
                                .database("catalog").initdbArgs("--encoding=UTF8").hostAuthMethod("scram-sha-256")
                                .configurationBase64("eD0x").build(),
                        "\"postgres_user\":\"owner\",\"postgres_password\":\"secret\",\"postgres_db\":\"catalog\","
                                + "\"postgres_initdb_args\":\"--encoding=UTF8\"," +
                                "\"postgres_host_auth_method\":\"scram-sha-256\",\"postgres_conf\":\"eD0x\""),
                Arguments.of("mysql", MysqlConfiguration.builder().rootPassword("root-secret").user("owner")
                                .password("secret").database("catalog").configurationBase64("eD0x").build(),
                        "\"mysql_root_password\":\"root-secret\",\"mysql_user\":\"owner\"," +
                                "\"mysql_password\":\"secret\",\"mysql_database\":\"catalog\",\"mysql_conf\":\"eD0x\""),
                Arguments.of("mariadb", MariadbConfiguration.builder().rootPassword("root-secret").user("owner")
                                .password("secret").database("catalog").configurationBase64("eD0x").build(),
                        "\"mariadb_root_password\":\"root-secret\",\"mariadb_user\":\"owner\"," +
                                "\"mariadb_password\":\"secret\",\"mariadb_database\":\"catalog\"," +
                                "\"mariadb_conf\":\"eD0x\""),
                Arguments.of("mongodb", MongodbConfiguration.builder().rootUsername("owner").rootPassword("secret")
                                .database("catalog").configurationBase64("eD0x").build(),
                        "\"mongo_initdb_root_username\":\"owner\",\"mongo_initdb_root_password\":\"secret\"," +
                                "\"mongo_initdb_database\":\"catalog\",\"mongo_conf\":\"eD0x\""),
                Arguments.of("redis",
                        RedisConfiguration.builder().password("secret").configurationBase64("eD0x").build(),
                        "\"redis_password\":\"secret\",\"redis_conf\":\"eD0x\""),
                Arguments.of("keydb",
                        KeydbConfiguration.builder().password("secret").configurationBase64("eD0x").build(),
                        "\"keydb_password\":\"secret\",\"keydb_conf\":\"eD0x\""),
                Arguments.of("dragonfly", DragonflyConfiguration.builder().password("secret").build(),
                        "\"dragonfly_password\":\"secret\""),
                Arguments.of("clickhouse", ClickhouseConfiguration.builder().adminUser("owner").adminPassword("secret"
                        ).build(),
                        "\"clickhouse_admin_user\":\"owner\",\"clickhouse_admin_password\":\"secret\"")
        );
    }

    @ParameterizedTest
    @MethodSource("engines")
    void createsEveryEngineWithOnlyItsVerifiedKeys(String engine, DatabaseConfiguration configuration,
                                                   String expected) {
        server.stubFor(post("/api/v1/databases/" + engine).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\"," +
                        "\"internal_db_url\":\"sensitive-url\"}")));

        var result = client().databases().create(createRequest(configuration));

        assertThat(result.uuid()).isEqualTo("created");
        assertThat(result.internalDbUrl()).isEqualTo("sensitive-url");
        assertThat(result.externalDbUrl()).isNull();
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/databases/" + engine)).withRequestBody(equalToJson(
                "{\"server_uuid\":\"server\",\"project_uuid\":\"project\",\"environment_uuid\":\"environment\","
                        + "\"instant_deploy\":false,\"is_public\":false," + expected + "}")));
        assertThat(configuration.toString()).doesNotContain("secret", "eD0x");
        assertThat(result.toString()).doesNotContain("sensitive-url");
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void mapsAllCommonPlacementAndRuntimeOptionsWithoutChangingValues() {
        server.stubFor(post("/api/v1/databases/postgresql").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\"}")));
        var request = CreateDatabaseRequest.builder(PostgresqlConfiguration.builder().build())
                .serverUuid("server").projectUuid("project").environmentName("Stage Blue").destinationUuid("dest")
                .name("Example").description("").image("postgres:17").isPublic(true).publicPort(54320).publicPortTimeout(30)
                .limitsMemory("512m").limitsMemorySwap("1g").limitsMemorySwappiness(0).limitsMemoryReservation("256m")
                .limitsCpus("0.5").limitsCpuset("0-1").limitsCpuShares(128).instantDeploy(true).tags(List.of("db")).build();

        client().databases().create(request);

        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/databases/postgresql")).withRequestBody(equalToJson("""
                {"server_uuid":"server","project_uuid":"project","environment_name":"Stage Blue","destination_uuid":"dest",
                 "name":"Example","description":"","image":"postgres:17","is_public":true,"public_port":54320,
                 "public_port_timeout":30,"limits_memory":"512m","limits_memory_swap":"1g","limits_memory_swappiness":0,
                 "limits_memory_reservation":"256m","limits_cpus":"0.5","limits_cpuset":"0-1","limits_cpu_shares":128,
                 "instant_deploy":true,"tags":["db"]}
                """)));
    }

    @Test
    void readsOnlyKnownDatabaseMetadataAndKeepsFutureEngineAndStatusValues() {
        String body = """
                {"uuid":"db","name":"Catalog","database_type":"standalone-future","status":"future:state",
                 "environment_id":42,"destination_id":7,"is_public":false,"public_port":null,"server_status":true,
                 "internal_db_url":"secret-url","postgres_password":"remote-secret","destination":{"server":{"token":"remote-secret"}}}
                """;
        server.stubFor(get("/api/v1/databases/db").willReturn(okJson(body)));
        server.stubFor(get("/api/v1/databases").willReturn(okJson("[" + body + "]")));

        var database = client().databases().get("db");
        var databases = client().databases().list();

        assertThat(database.databaseType()).isEqualTo("standalone-future");
        assertThat(database.status()).isEqualTo("future:state");
        assertThat(database.environmentId()).isEqualTo(42L);
        assertThat(database.destinationId()).isEqualTo(7L);
        assertThat(database.serverStatus()).isTrue();
        assertThat(database.internalDbUrl()).isEqualTo("secret-url");
        assertThat(database.toString()).doesNotContain("secret-url", "remote-secret");
        assertThat(databases).containsExactly(database);
        assertThatThrownBy(databases::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void readsPartialMetadataWithoutInventingConnectionStringsOrIdentifiers() {
        server.stubFor(get("/api/v1/databases/db").willReturn(okJson("{}")));
        var database = client().databases().get("db");
        assertThat(database.uuid()).isNull();
        assertThat(database.internalDbUrl()).isNull();
        assertThat(database.externalDbUrl()).isNull();
        assertThat(database.databaseType()).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void sendsEveryDatabaseDeletionChoiceExplicitly(boolean value) {
        server.stubFor(delete(urlPathEqualTo("/api/v1/databases/db")).willReturn(okJson("{\"message\":\"Queued\"}")));
        client().databases().delete("db", new DeleteDatabaseOptions(value, value, value, value, value));
        server.verify(1, deleteRequestedFor(urlPathEqualTo("/api/v1/databases/db"))
                .withQueryParam("delete_configurations", equalTo(Boolean.toString(value)))
                .withQueryParam("delete_volumes", equalTo(Boolean.toString(value)))
                .withQueryParam("delete_connected_networks", equalTo(Boolean.toString(value)))
                .withQueryParam("docker_cleanup", equalTo(Boolean.toString(value)))
                .withQueryParam("delete_backups", equalTo(Boolean.toString(value))));
    }

    @Test
    void stopsWithCleanupDisabledByDefaultAndSupportsExplicitCleanup() {
        server.stubFor(post(urlPathEqualTo("/api/v1/databases/db/stop")).willReturn(okJson("{\"message\":\"Queued\"}")));
        client().databases().stop("db");
        client().databases().stop("db", new StopDatabaseOptions(true));
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/databases/db/stop?docker_cleanup=false")));
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/databases/db/stop?docker_cleanup=true")));
    }

    @Test
    void runsBackupsThroughTheVerifiedPatchWithNoPreflightOrInventedRunPath() {
        server.stubFor(patch("/api/v1/databases/db/backups/schedule").willReturn(okJson("{\"message\":\"Updated\"}")));
        client().databases().backups().run("db", "schedule");
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/databases/db/backups/schedule"))
                .withRequestBody(equalToJson("{\"backup_now\":true}")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void updatesOnlySuppliedBackupFieldsIncludingFalseZeroEmptyAndExplicitNull() {
        server.stubFor(patch("/api/v1/databases/db/backups/schedule").willReturn(okJson("{\"message\":\"Updated\"}")));
        var request = DatabaseBackupRequest.builder().enabled(false).backupNow(false).dumpAll(false)
                .databasesToBackup(null).s3StorageUuid(null).s3StorageUuids(List.of())
                .databaseBackupRetentionDaysLocally(0).build();
        client().databases().backups().update("db", "schedule", request);
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/databases/db/backups/schedule"))
                .withRequestBody(equalToJson("""
                        {"enabled":false,"backup_now":false,"dump_all":false,"databases_to_backup":null,
                         "s3_storage_uuid":null,"s3_storage_uuids":[],"database_backup_retention_days_locally":0}
                        """)));
    }

    @Test
    void readsImmutableSchedulesAndExecutionEnvelopesWithoutExposingS3Credentials() {
        server.stubFor(get("/api/v1/databases/db/backups").willReturn(okJson("""
                [{"uuid":"schedule","frequency":"daily","save_s3":true,"s3_storage_uuids":["store"],
                  "s3":{"secret_key":"remote-secret"},"executions":[{"uuid":"execution","status":"future-status","size":123}]}]
                """)));
        server.stubFor(get("/api/v1/databases/db/backups/schedule/executions").willReturn(okJson("""
                {"executions":[{"uuid":"execution","status":"success","message":"sensitive-output","filename":"/private/archive",
                 "size":9223372036854775807,"created_at":"server-time"}]}
                """)));
        var schedules = client().databases().backups().list("db");
        var schedule = schedules.get(0);
        var executions = client().databases().backups().executions("db", "schedule");
        assertThat(schedule.executions().get(0).status()).isEqualTo("future-status");
        assertThat(schedule.toString()).doesNotContain("remote-secret");
        assertThatThrownBy(schedules::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(schedule.executions()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(schedule.s3StorageUuids()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(executions.executions().get(0).size()).isEqualTo(Long.MAX_VALUE);
        assertThat(executions.executions().get(0).createdAt()).isEqualTo("server-time");
        assertThat(executions.executions().get(0).message()).isEqualTo("sensitive-output");
        assertThat(executions.toString()).doesNotContain("sensitive-output", "/private/archive");
        assertThat(executions.executions().get(0).toString()).doesNotContain("sensitive-output", "/private/archive");
        assertThatThrownBy(executions.executions()::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void serializesEveryBackupSettingWithServerFieldNamesAndExactDecimals() {
        server.stubFor(post("/api/v1/databases/db/backups").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"schedule\"," +
                        "\"message\":\"Created\"}")));
        var settings = DatabaseBackupRequest.builder().frequency("0 2 * * *").enabled(false).saveS3(true)
                .disableLocalBackup(true).dumpAll(true).backupNow(true).databasesToBackup("catalog")
                .s3StorageUuid("primary").s3StorageUuids(List.of("primary", "replica"))
                .databaseBackupRetentionAmountLocally(1).databaseBackupRetentionDaysLocally(2)
                .databaseBackupRetentionMaxStorageLocally(new BigDecimal("1.25"))
                .databaseBackupRetentionAmountS3(3).databaseBackupRetentionDaysS3(4)
                .databaseBackupRetentionMaxStorageS3(new BigDecimal("2.5"))
                .timeout(600).missingBackupNotificationDays(5).build();

        var result = client().databases().backups().create("db", settings);

        assertThat(result.uuid()).isEqualTo("schedule");
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/databases/db/backups")).withRequestBody(equalToJson("""
                {"frequency":"0 2 * * *","enabled":false,"save_s3":true,"disable_local_backup":true,
                 "dump_all":true,"backup_now":true,"databases_to_backup":"catalog","s3_storage_uuid":"primary",
                 "s3_storage_uuids":["primary","replica"],"database_backup_retention_amount_locally":1,
                 "database_backup_retention_days_locally":2,"database_backup_retention_max_storage_locally":1.25,
                 "database_backup_retention_amount_s3":3,"database_backup_retention_days_s3":4,
                 "database_backup_retention_max_storage_s3":2.5,"timeout":600,"missing_backup_notification_days":5}
                """)));
    }

    private static Stream<Arguments> wrongFieldTypes() {
        return Stream.of(
                Arguments.of("get", "{\"environment_id\":\"42\"}"),
                Arguments.of("get", "{\"public_port\":1.5}"),
                Arguments.of("get", "{\"environment_id\":9223372036854775808}"),
                Arguments.of("get", "{\"server_status\":\"true\"}"),
                Arguments.of("get", "{\"internal_db_url\":42}"),
                Arguments.of("list", "[null]"),
                Arguments.of("list", "[42]"),
                Arguments.of("list", "[{\"database_type\":true}]"),
                Arguments.of("backupList", "[{\"enabled\":\"false\"}]"),
                Arguments.of("backupList", "[{\"s3_storage_uuids\":[null]}]"),
                Arguments.of("backupList", "[{\"executions\":[null]}]"),
                Arguments.of("backupList", "[{\"executions\":[{\"size\":1.5}]}]"),
                Arguments.of("executions", "{}"),
                Arguments.of("executions", "{\"executions\":null}"),
                Arguments.of("executions", "{\"executions\":[null]}"),
                Arguments.of("executions", "{\"executions\":[{\"size\":\"12\"}]}"),
                Arguments.of("executions", "{\"executions\":[{\"created_at\":false}]}"),
                Arguments.of("create", "{\"uuid\":42}"),
                Arguments.of("create", "{\"uuid\":\" \"}"),
                Arguments.of("backupCreate", "{\"uuid\":\"schedule\"}"),
                Arguments.of("backupCreate", "{\"message\":\"Created\"}")
        );
    }

    @ParameterizedTest
    @MethodSource("wrongFieldTypes")
    void rejectsWrongKnownTypesIncompleteEnvelopesAndMissingIdentifiers(String operation, String body) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody(body)));
        assertThatThrownBy(() -> invoke(client(), operation, "db")).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void sendsS3DeletionChoicesForSchedulesAndExecutions(boolean deleteS3) {
        server.stubFor(delete(urlPathEqualTo(path("deleteSchedule"))).willReturn(okJson("{\"message\":\"Deleted\"}")));
        server.stubFor(delete(urlPathEqualTo(path("deleteExecution"))).willReturn(okJson("{\"message\":\"Deleted\"}")));
        var backups = client().databases().backups();
        backups.deleteScheduleAndArchives("db", "schedule", new DeleteDatabaseBackupOptions(deleteS3));
        backups.deleteExecutionAndArchive("db", "schedule", "execution", new DeleteDatabaseBackupOptions(deleteS3));
        server.verify(1, deleteRequestedFor(urlPathEqualTo(path("deleteSchedule")))
                .withQueryParam("delete_s3", equalTo(Boolean.toString(deleteS3))));
        server.verify(1, deleteRequestedFor(urlPathEqualTo(path("deleteExecution")))
                .withQueryParam("delete_s3", equalTo(Boolean.toString(deleteS3))));
    }

    private static Stream<Arguments> failures() {
        return OPERATIONS.stream().flatMap(operation -> IntStream.of(400, 401, 403, 404, 409, 422, 429, 500)
                .mapToObj(status -> Arguments.of(operation, status)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesEveryOperationFailureWithoutRetriesOrSecretExposure(String operation, int status) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(status).withBody("remote-secret " + TOKEN)));
        assertThatThrownBy(() -> invoke(client(), operation, "db"))
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain(TOKEN, "remote-secret");
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> invalidResponses() {
        return OPERATIONS.stream().flatMap(operation -> Stream.of("", "null", "true", "42", "\"remote-secret\"",
                "{remote-secret", "{} {}", "[] []").map(body -> Arguments.of(operation, body)));
    }

    @ParameterizedTest
    @MethodSource("invalidResponses")
    void rejectsMalformedRootsAndTrailingContentWithoutLeakingValues(String operation, String body) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody(body)));
        assertThatThrownBy(() -> invoke(client(), operation, "db")).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("remote-secret");
    }

    private static Stream<Arguments> unexpectedStatuses() {
        return OPERATIONS.stream().flatMap(operation -> IntStream.of(status(operation) == 200 ? 201 : 200, 204, 307)
                .mapToObj(code -> Arguments.of(operation, code)));
    }

    @ParameterizedTest
    @MethodSource("unexpectedStatuses")
    void rejectsWrongSuccessCodesAndRedirects(String operation, int code) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(code).withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), operation, "db")).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n", "\u00a0"})
    void rejectsInvalidDatabaseIdentifiersBeforeSending(String uuid) {
        for (String operation : OPERATIONS) {
            if (!operation.equals("list") && !operation.equals("create")) {
                assertThatIllegalArgumentException().isThrownBy(() -> invoke(client(), operation, uuid));
            }
        }
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void encodesOpaqueIdentifiersAsSingleSegments() {
        server.stubFor(get("/api/v1/databases/db%2F%3F%23%25%C3%A9").willReturn(okJson("{}")));
        client().databases().get("db/?#%é");
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void rejectsInvalidNestedIdentifiersAndNullOptionsBeforeSending() {
        var client = client();
        var backups = client.databases().backups();
        assertThatIllegalArgumentException().isThrownBy(() -> client.databases().create(null));
        assertThatIllegalArgumentException().isThrownBy(() -> client.databases().delete("db", null));
        assertThatIllegalArgumentException().isThrownBy(() -> client.databases().stop("db", null));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.create("db", null));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.update("db", "schedule", null));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.run("db", ".."));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.executions("db", " "));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.deleteScheduleAndArchives("db", "schedule",
                null));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.deleteExecutionAndArchive("db", "schedule", "..",
                new DeleteDatabaseBackupOptions(false)));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.deleteExecutionAndArchive("db", "schedule",
                "execution", null));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.create("db",
                DatabaseBackupRequest.builder().enabled(false).build()));
        assertThatIllegalArgumentException().isThrownBy(() -> backups.create("db", DatabaseBackupRequest.builder()
                .frequency("daily").disableLocalBackup(true).build()));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "start", "stop", "restart", "delete", "backupCreate", "backupUpdate",
            "backupRun", "deleteSchedule", "deleteExecution"})
    void requiresWriteAcknowledgements(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody("{}")));
        assertThatThrownBy(() -> invoke(client(), operation, "db")).isInstanceOf(CoolifySerializationException.class);
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "start", "stop", "restart", "delete", "backupCreate", "backupUpdate",
            "backupRun", "deleteSchedule", "deleteExecution"})
    void appliesWriteTimeoutsAfterSeparateHttpsPreparationWithoutRetrying(String operation) {
        server.stubFor(get("/api/v1/databases/db").willReturn(okJson("{}")));
        client().databases().get("db");
        var shortDeadlineClient = client(Duration.ofMillis(500));
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withFixedDelay(2000).withHeader("Content-Type", "application/json")
                .withBody(response(operation))));
        assertThatThrownBy(() -> invoke(shortDeadlineClient, operation, "db"))
                .isInstanceOf(CoolifyConnectionException.class).hasCauseInstanceOf(HttpTimeoutException.class);
        assertThat(server.getAllServeEvents()).hasSize(2);
    }
}
