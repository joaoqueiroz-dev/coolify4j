package dev.joaoqueiroz.coolify4j;

import java.math.BigDecimal;
import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.application.storage.ApplicationStorageList;
import dev.joaoqueiroz.coolify4j.resource.application.storage.CreateFileStorageRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.CreatePersistentStorageRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.FileMountMode;
import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageBackupScheduleRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.StorageReference;
import dev.joaoqueiroz.coolify4j.resource.application.storage.UpdateFileStorageRequest;
import dev.joaoqueiroz.coolify4j.resource.application.storage.UpdatePersistentStorageRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.request;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationStoragesHttpTest {
    private static final String ROOT = "/api/v1/applications/app/storages";
    private static LocalHttpsFixture fixture;
    private static WireMockServer server;

    @TempDir
    static Path tlsDirectory;

    @BeforeAll
    static void startServer() throws Exception {
        fixture = LocalHttpsFixture.start(tlsDirectory);
        server = fixture.server();
    }

    @AfterAll
    static void stopServer() {
        if (fixture != null) {
            fixture.close();
        }
    }

    @BeforeEach
    void resetServer() {
        server.resetAll();
    }

    private CoolifyClient client() {
        return client(Duration.ofSeconds(10));
    }

    private CoolifyClient client(Duration timeout) {
        return new CoolifyClient(CoolifyClient.builder().baseUrl(server.baseUrl())
                .apiToken("storage-test-token").requestTimeout(timeout), fixture.httpClient());
    }

    private static String scheduleResponse() {
        return """
                {"uuid":"schedule","message":"Schedule saved","storage_uuid":"storage","storage_type":"persistent",
                 "frequency":"daily","enabled":false,"save_s3":true,"disable_local_backup":false,
                 "stop_during_backup":false,"s3_storage_uuid":"s3-one","s3_storage_uuids":["s3-one","s3-two"],
                 "retention_amount_locally":7,"retention_days_locally":0,"retention_max_storage_locally":2.5,
                 "retention_amount_s3":5,"retention_days_s3":30,"retention_max_storage_s3":0.25,
                 "timeout":120,"missing_backup_notification_days":3,"future_field":true}
                """;
    }

    @Test
    void listsBothStorageKindsAndProtectsSensitiveContentAndCollections() {
        server.stubFor(get(ROOT).willReturn(okJson("""
                {"persistent_storages":[{"id":1,"uuid":"volume","name":"app-data","mount_path":"/data",
                 "host_path":null,"is_preview_suffix_enabled":false,"future":42}],
                 "file_storages":[{"id":2,"uuid":"file","fs_path":"/host/file","mount_path":"/etc/config",
                 "content":"fake-secret","is_directory":false,"is_host_file":false,"is_based_on_git":true,
                 "is_preview_suffix_enabled":true,"is_binary":false,"is_too_large":false},
                 {"uuid":"hidden","is_directory":true}]}
                """)));
        var currentClient = client();
        var storages = currentClient.applications().storages();
        assertThat(storages).isSameAs(currentClient.applications().storages());

        ApplicationStorageList result = storages.list("app");

        assertThat(result.persistentStorages().get(0).name()).isEqualTo("app-data");
        assertThat(result.persistentStorages().get(0).isPreviewSuffixEnabled()).isFalse();
        assertThat(result.fileStorages().get(0).content()).isEqualTo("fake-secret");
        assertThat(result.fileStorages().get(0).isBasedOnGit()).isTrue();
        assertThat(result.fileStorages().get(1).content()).isNull();
        assertThat(result.fileStorages().get(1).isHostFile()).isNull();
        assertThat(result.toString()).doesNotContain("fake-secret", "/host/file");
        assertThat(result.fileStorages().get(0).toString()).doesNotContain("fake-secret");
        assertThatThrownBy(result.fileStorages()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(result.persistentStorages()::clear).isInstanceOf(UnsupportedOperationException.class);
        server.verify(getRequestedFor(urlEqualTo(ROOT))
                .withHeader("Authorization", equalTo("Bearer storage-test-token"))
                .withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void createsPersistentStorageWithoutFollowUpOrInventedHostFields() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"uuid\":\"volume\",\"name\":\"app-data\",\"mount_path\":\"/data\"}")));

        var storage = client().applications().storages()
                .createPersistent("app", new CreatePersistentStorageRequest("data", "/data"));

        assertThat(storage.uuid()).isEqualTo("volume");
        server.verify(1, postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"type\":\"persistent\",\"name\":\"data\",\"mount_path\":\"/data\"}")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @EnumSource(FileMountMode.class)
    void createsEachFileModeWithExactDiscriminators(FileMountMode mode) {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"id\":9,\"mount_path\":\"/config\"}")));
        var request = CreateFileStorageRequest.builder(mode, "/config").fsPath("/host/source").build();

        var storage = client().applications().storages().createFile("app", request);

        assertThat(storage.id()).isEqualTo(9L);
        assertThat(storage.uuid()).isNull();
        server.verify(postRequestedFor(urlEqualTo(ROOT))
                .withRequestBody(matchingJsonPath("$.type", equalTo("file")))
                .withRequestBody(matchingJsonPath("$.is_directory",
                        equalTo(Boolean.toString(mode == FileMountMode.DIRECTORY))))
                .withRequestBody(matchingJsonPath("$.is_host_file",
                        equalTo(Boolean.toString(mode == FileMountMode.HOST_FILE))))
                .withRequestBody(matchingJsonPath("$.fs_path", equalTo("/host/source"))));
    }

    @Test
    void createsManagedContentUnchangedAndPreservesContentNullVersusOmission() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"file\"}")));
        var builder = CreateFileStorageRequest.builder(FileMountMode.MANAGED_FILE, "/config");
        var omitted = builder.build();
        var explicitNull = builder.content(null).build();
        var withContent = builder.content("fake-secret\nsecond=$VALUE").build();

        var storages = client().applications().storages();
        storages.createFile("app", omitted);
        server.verify(postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"type\":\"file\",\"mount_path\":\"/config\",\"is_directory\":false,\"is_host_file\":false}")));
        server.resetRequests();
        storages.createFile("app", explicitNull);
        server.verify(postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"type\":\"file\",\"mount_path\":\"/config\",\"is_directory\":false,\"is_host_file\":false," +
                        "\"content\":null}")));
        server.resetRequests();
        storages.createFile("app", withContent);
        server.verify(postRequestedFor(urlEqualTo(ROOT)).withRequestBody(matchingJsonPath("$.content",
                equalTo("fake-secret\nsecond=$VALUE"))));
        assertThat(omitted.hasContent()).isFalse();
        assertThat(explicitNull.hasContent()).isTrue();
        assertThat(explicitNull.content()).isNull();
        assertThat(builder.toString()).doesNotContain("fake-secret", "/config");
        assertThat(withContent.toString()).doesNotContain("fake-secret");
    }

    @Test
    void updatesPersistentByUuidAndLegacyIdWithOnlySuppliedFields() {
        server.stubFor(patch(ROOT).willReturn(okJson("{\"id\":1,\"uuid\":\"volume\"}")));
        var builder = UpdatePersistentStorageRequest.builder(StorageReference.byUuid("volume"))
                .previewSuffixEnabled(false);
        var snapshot = builder.build();
        builder.name("renamed").mountPath("/other");

        client().applications().storages().updatePersistent("app", snapshot);

        server.verify(patchRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"type\":\"persistent\",\"uuid\":\"volume\",\"is_preview_suffix_enabled\":false}")));
        server.resetRequests();
        client().applications().storages().updatePersistent("app",
                UpdatePersistentStorageRequest.builder(StorageReference.byId(1)).name("new-name").build());
        server.verify(patchRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"type\":\"persistent\",\"id\":1,\"name\":\"new-name\"}")));
        assertThat(snapshot.name()).isNull();
        assertThat(builder.toString()).doesNotContain("renamed");
    }

    @Test
    void updatesFileContentNullWithoutTreatingAcknowledgementAsRemoteCompletion() {
        server.stubFor(patch(ROOT).willReturn(okJson(
                "{\"uuid\":\"file\",\"mount_path\":\"/config\",\"is_directory\":false}")));
        var request = UpdateFileStorageRequest.builder(StorageReference.byUuid("file"))
                .content(null).previewSuffixEnabled(true).build();

        var result = client().applications().storages().updateFile("app", request);

        assertThat(result.content()).isNull();
        server.verify(patchRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"type\":\"file\",\"uuid\":\"file\",\"content\":null,\"is_preview_suffix_enabled\":true}")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 201})
    void setsScheduleWithAllTypedOptionsAndSnapshotsS3Destinations(int successStatus) {
        server.stubFor(put(ROOT + "/storage/backups").willReturn(aResponse().withStatus(successStatus)
                .withHeader("Content-Type", "application/json").withBody(scheduleResponse())));
        var destinations = new ArrayList<>(List.of("s3-one", "s3-two"));
        var builder = StorageBackupScheduleRequest.builder("daily").enabled(false).saveS3(true)
                .disableLocalBackup(false).stopDuringBackup(false).s3StorageUuid("s3-one")
                .s3StorageUuids(destinations).retentionAmountLocally(7).retentionDaysLocally(0)
                .retentionMaxStorageLocally(new BigDecimal("2.5")).retentionAmountS3(5).retentionDaysS3(30)
                .retentionMaxStorageS3(new BigDecimal("0.25")).timeout(120).missingBackupNotificationDays(3);
        var request = builder.build();
        destinations.clear();
        builder.enabled(true);

        var result = client().applications().storages().setBackupSchedule("app", "storage", request);

        assertThat(request.s3StorageUuids()).containsExactly("s3-one", "s3-two");
        assertThat(result.uuid()).isEqualTo("schedule");
        assertThat(result.retentionMaxStorageS3()).isEqualByComparingTo("0.25");
        assertThat(result.enabled()).isFalse();
        assertThatThrownBy(result.s3StorageUuids()::clear).isInstanceOf(UnsupportedOperationException.class);
        server.verify(putRequestedFor(urlEqualTo(ROOT + "/storage/backups")).withRequestBody(equalToJson("""
                {"frequency":"daily","enabled":false,"save_s3":true,"disable_local_backup":false,
                 "stop_during_backup":false,"s3_storage_uuid":"s3-one","s3_storage_uuids":["s3-one","s3-two"],
                 "retention_amount_locally":7,"retention_days_locally":0,"retention_max_storage_locally":2.5,
                 "retention_amount_s3":5,"retention_days_s3":30,"retention_max_storage_s3":0.25,
                 "timeout":120,"missing_backup_notification_days":3}
                """)));
        assertThat(result.toString()).doesNotContain("s3-one");
        assertThat(request.toString()).doesNotContain("s3-one");
    }

    @Test
    void replacementOmitsUnsetOptionsAndPreservesFutureResponseTypes() {
        server.stubFor(put(ROOT + "/storage/backups").willReturn(okJson("""
                {"uuid":"schedule","message":"Saved","storage_uuid":"storage",
                 "storage_type":"future-type","frequency":"0 2 * * *"}
                """)));

        var result = client().applications().storages().setBackupSchedule("app", "storage",
                StorageBackupScheduleRequest.builder("0 2 * * *").build());

        assertThat(result.storageType()).isEqualTo("future-type");
        assertThat(result.enabled()).isNull();
        server.verify(putRequestedFor(urlEqualTo(ROOT + "/storage/backups"))
                .withRequestBody(equalToJson("{\"frequency\":\"0 2 * * *\"}")));
    }

    @Test
    void queuesBackupUsingExistingScheduleAndDeletesScheduleArchivesExplicitly() {
        server.stubFor(post(ROOT + "/storage/backups/run")
                .willReturn(okJson("{\"uuid\":\"schedule\",\"message\":\"Queued\"}")));
        server.stubFor(delete(ROOT + "/storage/backups")
                .willReturn(okJson("{\"message\":\"Schedule and archives deleted\"}")));
        server.stubFor(delete(ROOT + "/storage").willReturn(okJson("{\"message\":\"Storage deleted\"}")));
        var storages = client().applications().storages();

        assertThat(storages.runBackup("app", "storage").uuid()).isEqualTo("schedule");
        assertThat(storages.deleteBackupScheduleAndArchives("app", "storage").message()).contains("archives");
        assertThat(storages.delete("app", "storage").message()).isEqualTo("Storage deleted");

        assertThat(server.getAllServeEvents()).hasSize(3).allSatisfy(event ->
                assertThat(event.getRequest().getBodyAsString()).isNullOrEmpty());
        server.verify(1, postRequestedFor(urlEqualTo(ROOT + "/storage/backups/run")));
        server.verify(1, deleteRequestedFor(urlEqualTo(ROOT + "/storage/backups")));
    }

    static Stream<String> operations() {
        return Stream.of("list", "createPersistent", "createFile", "updatePersistent", "updateFile",
                "delete", "schedule", "run", "deleteSchedule");
    }

    static String method(String operation) {
        return switch (operation) {
            case "list" -> "GET";
            case "createPersistent", "createFile", "run" -> "POST";
            case "updatePersistent", "updateFile" -> "PATCH";
            case "schedule" -> "PUT";
            default -> "DELETE";
        };
    }

    static String path(String operation) {
        return switch (operation) {
            case "delete" -> ROOT + "/storage";
            case "schedule", "deleteSchedule" -> ROOT + "/storage/backups";
            case "run" -> ROOT + "/storage/backups/run";
            default -> ROOT;
        };
    }

    static int status(String operation) {
        return operation.startsWith("create") ? 201 : 200;
    }

    static Object invoke(CoolifyClient currentClient, String operation) {
        var storages = currentClient.applications().storages();
        return switch (operation) {
            case "list" -> storages.list("app");
            case "createPersistent" ->
                    storages.createPersistent("app", new CreatePersistentStorageRequest("data", "/data"));
            case "createFile" -> storages.createFile("app",
                    CreateFileStorageRequest.builder(FileMountMode.MANAGED_FILE, "/config").content("fake-secret").build());
            case "updatePersistent" -> storages.updatePersistent("app",
                    UpdatePersistentStorageRequest.builder(StorageReference.byUuid("storage")).name("data").build());
            case "updateFile" -> storages.updateFile("app",
                    UpdateFileStorageRequest.builder(StorageReference.byUuid("storage")).content("fake-secret").build());
            case "delete" -> storages.delete("app", "storage");
            case "schedule" -> storages.setBackupSchedule("app", "storage",
                    StorageBackupScheduleRequest.builder("daily").build());
            case "run" -> storages.runBackup("app", "storage");
            default -> storages.deleteBackupScheduleAndArchives("app", "storage");
        };
    }

    static Stream<Arguments> failures() {
        return operations().flatMap(operation -> Stream.of(400, 401, 403, 404, 409, 422, 429, 500)
                .map(status -> Arguments.of(operation, status)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesFailuresWithoutLeakingSensitiveBodiesOrRetrying(String operation, int failureStatus) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(failureStatus).withBody("fake-secret")));

        assertThatThrownBy(() -> invoke(client(), operation))
                .isInstanceOfSatisfying(CoolifyApiException.class,
                        exception -> assertThat(exception.statusCode()).isEqualTo(failureStatus))
                .hasNoCause().hasMessageNotContaining("fake-secret");

        server.verify(1, anyRequestedFor(urlEqualTo(path(operation))));
    }

    @ParameterizedTest
    @MethodSource("operations")
    void rejectsMalformedRootsMissingEvidenceRedirectsAndUnexpectedStatuses(String operation) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json")
                .withBody("{fake-secret")));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("fake-secret");
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody("{}")));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class);
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(aResponse().withStatus(202)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifyApiException.class);
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(aResponse().withStatus(307)
                .withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    static Stream<Arguments> malformedTypes() {
        return Stream.of(
                Arguments.of("list", "{\"persistent_storages\":[],\"file_storages\":[null]}"),
                Arguments.of("list", "{\"persistent_storages\":[{\"id\":\"secret\"}],\"file_storages\":[]}"),
                Arguments.of("createFile", "{\"id\":1,\"is_directory\":\"true\"}"),
                Arguments.of("updatePersistent", "{\"uuid\":\"volume\",\"is_preview_suffix_enabled\":1}"),
                Arguments.of("schedule", scheduleResponse().replace("\"retention_amount_s3\":5",
                        "\"retention_amount_s3\":\"5\"")),
                Arguments.of("schedule", scheduleResponse().replace("[\"s3-one\",\"s3-two\"]", "[null]")),
                Arguments.of("run", "{\"message\":\"Queued\"}"));
    }

    @ParameterizedTest
    @MethodSource("malformedTypes")
    void rejectsIncompatibleKnownTypesAndIncompleteResponses(String operation, String body) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody(body)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause();
    }

    @ParameterizedTest
    @ValueSource(strings = {"createFile", "updateFile", "delete", "schedule", "run", "deleteSchedule"})
    void appliesWriteTimeoutWithoutRepeatingRemoteOperations(String operation) {
        server.stubFor(get(ROOT).willReturn(okJson("{\"persistent_storages\":[],\"file_storages\":[]}")));
        client().applications().storages().list("app");
        server.resetRequests();
        var currentClient = client(Duration.ofMillis(500));
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withFixedDelay(2000)));

        assertThatThrownBy(() -> invoke(currentClient, operation)).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(HttpTimeoutException.class);

        server.verify(1, anyRequestedFor(urlEqualTo(path(operation))));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n"})
    void rejectsInvalidIdentifiersBeforeNetwork(String identifier) {
        var storages = client().applications().storages();
        assertThatIllegalArgumentException().isThrownBy(() -> storages.list(identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> storages.createPersistent(identifier,
                new CreatePersistentStorageRequest("data", "/data")));
        assertThatIllegalArgumentException().isThrownBy(() -> storages.delete("app", identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> storages.runBackup(identifier, "storage"));
        assertThatIllegalArgumentException().isThrownBy(() -> storages.runBackup("app", identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> storages.setBackupSchedule("app", identifier,
                StorageBackupScheduleRequest.builder("daily").build()));
        assertThatIllegalArgumentException().isThrownBy(() ->
                storages.deleteBackupScheduleAndArchives("app", identifier));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void validatesRequestsWithoutReadingOrChangingLocalHostPaths() {
        assertThatIllegalArgumentException().isThrownBy(() -> new CreatePersistentStorageRequest("", "/data"));
        assertThatIllegalArgumentException().isThrownBy(() -> StorageReference.byId(0));
        assertThatIllegalArgumentException().isThrownBy(() -> new StorageReference("uuid", 1L));
        assertThatIllegalArgumentException().isThrownBy(() ->
                CreateFileStorageRequest.builder(FileMountMode.DIRECTORY, "/data").build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                CreateFileStorageRequest.builder(FileMountMode.HOST_FILE, "/data").fsPath("/host").content(null).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                UpdatePersistentStorageRequest.builder(StorageReference.byUuid("volume")).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                UpdateFileStorageRequest.builder(StorageReference.byUuid("file")).build());
        assertThatIllegalArgumentException().isThrownBy(() -> client().applications().storages().createFile("app",
                null));
        assertThatIllegalArgumentException().isThrownBy(() ->
                client().applications().storages().setBackupSchedule("app", "storage", null));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsInvalidScheduleRangesAndDestinationCombinations() {
        assertThatIllegalArgumentException().isThrownBy(() -> StorageBackupScheduleRequest.builder(" ").build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").disableLocalBackup(true).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").saveS3(true).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").saveS3(true).s3StorageUuids(List.of()).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").saveS3(true).s3StorageUuid("other")
                        .s3StorageUuids(List.of("destination")).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").s3StorageUuids(List.of("same", "same")).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").timeout(59).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").retentionAmountLocally(10001).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").retentionDaysS3(-1).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").retentionMaxStorageS3(new BigDecimal("-0.1")).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                StorageBackupScheduleRequest.builder("daily").missingBackupNotificationDays(366).build());
    }

    @Test
    void encodesBothOpaqueIdentifiersAsSinglePathSegments() {
        server.stubFor(post("/api/v1/applications/a%2Fb/storages/c%2Fd%3F%23/backups/run")
                .willReturn(okJson("{\"uuid\":\"schedule\",\"message\":\"Queued\"}")));

        client().applications().storages().runBackup("a/b", "c/d?#");

        server.verify(1, postRequestedFor(urlEqualTo(
                "/api/v1/applications/a%2Fb/storages/c%2Fd%3F%23/backups/run")));
    }
}
