package dev.joaoqueiroz.coolify4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.deployment.Deployment;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeploymentObservabilityHttpTest {
    private static final String TOKEN = "42|deployment-observability-test-secret";
    private static final List<String> READ_OPERATIONS = List.of("list", "get", "history");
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
        return new CoolifyClient(CoolifyClient.builder().baseUrl(server.baseUrl()).apiToken(TOKEN)
                .requestTimeout(Duration.ofSeconds(10)), fixture.httpClient());
    }

    private static String path(String operation) {
        return switch (operation) {
            case "list" -> "/api/v1/deployments";
            case "get" -> "/api/v1/deployments/deployment";
            case "history" -> "/api/v1/deployments/applications/application";
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    private void stub(String operation, String deploymentJson) {
        String body = switch (operation) {
            case "list" -> "[" + deploymentJson + "]";
            case "get" -> deploymentJson;
            case "history" -> "{\"count\":1,\"deployments\":[" + deploymentJson + "]}";
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
        server.stubFor(get(urlPathEqualTo(path(operation))).willReturn(okJson(body)));
    }

    private Deployment read(CoolifyClient client, String operation) {
        return switch (operation) {
            case "list" -> client.deployments().list().get(0);
            case "get" -> client.deployments().get("deployment");
            case "history" -> client.deployments().listForApplication("application", 3, 5).deployments().get(0);
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "history"})
    void exposesRawLogsAndActualTimestampsAcrossExistingReads(String operation) {
        stub(operation, """
                {"id":5,"deployment_uuid":"deployment","status":"finished","application_id":"9",
                 "logs":"[{\\"output\\":\\"remote-secret\\\\nline\\"}]",
                 "created_at":"2026-12-10T15:00:00.123456Z","updated_at":"2026-12-10T15:02:30Z",
                 "deploy_started_at":"2026-12-10T15:01:00Z","finished_at":"2026-12-10T15:01:38Z",
                 "configuration_snapshot":{"secret":"hidden"},"future_field":{"ignored":true}}
                """);

        var deployment = read(client(), operation);

        assertThat(deployment.logs()).isEqualTo("[{\"output\":\"remote-secret\\nline\"}]");
        assertThat(deployment.createdAt()).isEqualTo("2026-12-10T15:00:00.123456Z");
        assertThat(deployment.updatedAt()).isEqualTo("2026-12-10T15:02:30Z");
        assertThat(deployment.deployStartedAt()).isEqualTo("2026-12-10T15:01:00Z");
        assertThat(deployment.finishedAt()).isEqualTo("2026-12-10T15:01:38Z");
        assertThat(deployment.toString()).isEqualTo("Deployment[metadata=redacted]");
        server.verify(1, getRequestedFor(urlPathEqualTo(path(operation)))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
        if (operation.equals("history")) {
            server.verify(getRequestedFor(urlPathEqualTo(path(operation)))
                    .withQueryParam("skip", equalTo("3")).withQueryParam("take", equalTo("5")));
        }
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "history"})
    void preservesMissingObservabilityFieldsForOlderOrPermissionLimitedResponses(String operation) {
        stub(operation, "{\"deployment_uuid\":\"deployment\",\"status\":\"queued\"}");

        var deployment = read(client(), operation);

        assertThat(deployment.logs()).isNull();
        assertThat(deployment.createdAt()).isNull();
        assertThat(deployment.updatedAt()).isNull();
        assertThat(deployment.deployStartedAt()).isNull();
        assertThat(deployment.finishedAt()).isNull();
        assertThat(deployment).isEqualTo(new Deployment(null, "deployment", "queued", null, null, null));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "history"})
    void preservesExplicitNullObservabilityFieldsWithoutFabricatingDatesOrLogs(String operation) {
        stub(operation, """
                {"logs":null,"created_at":null,"updated_at":null,"deploy_started_at":null,"finished_at":null}
                """);

        var deployment = read(client(), operation);

        assertThat(deployment.logs()).isNull();
        assertThat(deployment.createdAt()).isNull();
        assertThat(deployment.updatedAt()).isNull();
        assertThat(deployment.deployStartedAt()).isNull();
        assertThat(deployment.finishedAt()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "history"})
    void distinguishesEmptyLogsAndPreservesUnparsedTimestampStrings(String operation) {
        stub(operation, """
                {"logs":"","created_at":"2026-12-10 15:00:00+03:00","updated_at":"future-format",
                 "deploy_started_at":"","finished_at":"2026-12-10T12:00:00-03:00"}
                """);

        var deployment = read(client(), operation);

        assertThat(deployment.logs()).isEmpty();
        assertThat(deployment.createdAt()).isEqualTo("2026-12-10 15:00:00+03:00");
        assertThat(deployment.updatedAt()).isEqualTo("future-format");
        assertThat(deployment.deployStartedAt()).isEmpty();
        assertThat(deployment.finishedAt()).isEqualTo("2026-12-10T12:00:00-03:00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "not JSON", "{broken", "line1\nline2\u001b[31merror"})
    void doesNotParseOrNormalizeTheInnerLogString(String logs) {
        String escapedLogs = logs.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\u001b", "\\u001b");
        stub("get", "{\"logs\":\"" + escapedLogs + "\"}");

        var deployment = client().deployments().get("deployment");

        assertThat(deployment.logs()).isEqualTo(logs);
        assertThat(deployment.toString()).doesNotContain(logs);
    }

    private static Stream<Arguments> incompatibleObservabilityFields() {
        return READ_OPERATIONS.stream().flatMap(operation ->
                Stream.of("logs", "created_at", "updated_at", "deploy_started_at", "finished_at")
                        .flatMap(field -> Stream.of("123", "true", "[]", "{\"secret\":\"remote-secret\"}")
                                .map(value -> Arguments.of(operation, field, value))));
    }

    @ParameterizedTest
    @MethodSource("incompatibleObservabilityFields")
    void rejectsNonStringLogsAndTimestampsWithoutLeakingParserInput(String operation, String field, String value) {
        stub(operation, "{\"" + field + "\":" + value + "}");

        assertThatThrownBy(() -> read(client(), operation)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("remote-secret").hasMessageNotContaining(TOKEN);
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void retainsLegacyConstructorAndIncludesNewComponentsInRecordEquality() {
        var legacy = new Deployment(1L, "deployment", "finished", "commit", 2L, "3");
        var withoutObservability = new Deployment(1L, "deployment", "finished", "commit", 2L, "3",
                null, null, null, null, null);
        var withObservability = new Deployment(1L, "deployment", "finished", "commit", 2L, "3",
                "sensitive-log", "created", "updated", "started", "finished");

        assertThat(legacy).isEqualTo(withoutObservability);
        assertThat(withObservability).isNotEqualTo(legacy);
        assertThat(withObservability.logs()).isEqualTo("sensitive-log");
        assertThat(withObservability.toString()).isEqualTo(legacy.toString()).doesNotContain("sensitive-log");
    }
}
