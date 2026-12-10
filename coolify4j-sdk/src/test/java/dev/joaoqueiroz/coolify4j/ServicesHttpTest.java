package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceRequest;
import dev.joaoqueiroz.coolify4j.resource.service.DeleteServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.RestartServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.ServiceContainerUrl;
import dev.joaoqueiroz.coolify4j.resource.service.StopServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariableRequest;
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

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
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

class ServicesHttpTest {
    private static final String TOKEN = "42|service-test-secret";
    private static final List<String> OPERATIONS = List.of("list", "get", "create", "start", "stop", "restart",
            "delete", "envList", "envCreate", "envUpdate", "envBulk", "envDelete");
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

    private static CreateServiceRequest.Builder creation() {
        return CreateServiceRequest.oneClick("n8n").projectUuid("project").serverUuid("server")
                .environmentUuid("environment");
    }

    private static String path(String operation) {
        return switch (operation) {
            case "list", "create" -> "/api/v1/services";
            case "start", "stop", "restart" -> "/api/v1/services/stack/" + operation;
            case "envList", "envCreate", "envUpdate" -> "/api/v1/services/stack/envs";
            case "envBulk" -> "/api/v1/services/stack/envs/bulk";
            case "envDelete" -> "/api/v1/services/stack/envs/variable";
            default -> "/api/v1/services/stack";
        };
    }

    private static String method(String operation) {
        return switch (operation) {
            case "create", "start", "stop", "restart", "envCreate" -> "POST";
            case "envUpdate", "envBulk" -> "PATCH";
            case "delete", "envDelete" -> "DELETE";
            default -> "GET";
        };
    }

    private static int status(String operation) {
        return List.of("create", "envCreate", "envUpdate", "envBulk").contains(operation) ? 201 : 200;
    }

    private static String response(String operation) {
        return switch (operation) {
            case "list", "envList" -> "[]";
            case "get" -> "{\"uuid\":\"stack\"}";
            case "create" -> "{\"uuid\":\"stack\",\"domains\":[]}";
            case "envCreate", "envUpdate" -> "{\"uuid\":\"variable\"}";
            case "envBulk" -> "[{\"uuid\":\"variable\"}]";
            default -> "{\"message\":\"Queued\"}";
        };
    }

    private Object invoke(CoolifyClient client, String operation, String uuid) {
        var services = client.services();
        var variables = services.environmentVariables();
        var variable = ServiceEnvironmentVariableRequest.builder("KEY").value("secret").build();
        return switch (operation) {
            case "list" -> services.list();
            case "get" -> services.get(uuid);
            case "create" -> services.create(creation().build());
            case "start" -> services.start(uuid);
            case "stop" -> services.stop(uuid);
            case "restart" -> services.restart(uuid);
            case "delete" -> services.delete(uuid, DeleteServiceOptions.defaults());
            case "envList" -> variables.list(uuid);
            case "envCreate" -> variables.create(uuid, variable);
            case "envUpdate" -> variables.update(uuid, variable);
            case "envBulk" -> variables.upsertAll(uuid, List.of(variable));
            case "envDelete" -> variables.delete(uuid, "variable");
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    private static Stream<String> operations() {
        return OPERATIONS.stream();
    }

    private static Stream<String> writes() {
        return OPERATIONS.stream().filter(operation -> !method(operation).equals("GET"));
    }

    @ParameterizedTest
    @MethodSource("operations")
    void usesExactMethodPathAuthenticationAndAcknowledgement(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json")
                .withBody(response(operation))));
        CoolifyClient client = client();

        assertThat(invoke(client, operation, "stack")).isNotNull();
        assertThat(client.services()).isSameAs(client.services());
        assertThat(client.services().environmentVariables()).isSameAs(client.services().environmentVariables());
        server.verify(1, anyRequestedFor(urlPathEqualTo(path(operation)))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
        if (List.of("create", "envCreate", "envUpdate", "envBulk").contains(operation)) {
            server.verify(1, anyRequestedFor(urlPathEqualTo(path(operation)))
                    .withHeader("Content-Type", equalTo("application/json")));
        } else {
            assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
            server.verify(1, anyRequestedFor(urlPathEqualTo(path(operation)))
                    .withHeader("Content-Type", absent()));
        }
    }

    @Test
    void mapsStackMetadataWithoutFabricatingHiddenFieldsOrExposingNestedSecrets() {
        server.stubFor(get("/api/v1/services/stack").willReturn(okJson("""
                {"uuid":"stack","name":"Workflow","description":"Example","service_type":"future-template",
                 "status":"running:healthy:excluded","server_status":true,"environment_id":3,"server_id":7,
                 "destination_id":9,"destination_type":"App\\\\Models\\\\StandaloneDocker",
                 "connect_to_docker_network":false,"is_container_label_escape_enabled":true,
                 "redact_all_env_values_in_logs":false,"docker_compose_raw":"password: secret",
                 "docker_compose":"parsed secret","created_at":"2026-12-10T10:00:00Z",
                 "updated_at":"2026-12-10T11:00:00Z","deleted_at":null,
                 "applications":[{"fqdn":"https://example.test","secret":"nested"}],
                 "databases":[{"password":"nested"}],"destination":{"server":{"token":"nested"}}}
                """)));

        var result = client().services().get("stack");

        assertThat(result.serviceType()).isEqualTo("future-template");
        assertThat(result.status()).isEqualTo("running:healthy:excluded");
        assertThat(result.serverStatus()).isTrue();
        assertThat(result.environmentId()).isEqualTo(3L);
        assertThat(result.serverId()).isEqualTo(7L);
        assertThat(result.destinationId()).isEqualTo(9L);
        assertThat(result.connectToDockerNetwork()).isFalse();
        assertThat(result.isContainerLabelEscapeEnabled()).isTrue();
        assertThat(result.redactAllEnvValuesInLogs()).isFalse();
        assertThat(result.dockerComposeRaw()).isEqualTo("password: secret");
        assertThat(result.dockerCompose()).isEqualTo("parsed secret");
        assertThat(result.createdAt()).isEqualTo("2026-12-10T10:00:00Z");
        assertThat(result.updatedAt()).isEqualTo("2026-12-10T11:00:00Z");
        assertThat(result.deletedAt()).isNull();
        assertThat(result.toString()).isEqualTo("Service[content=redacted]");

        server.stubFor(get("/api/v1/services").willReturn(okJson("[{\"uuid\":\"stack\"}]")));
        var list = client().services().list();
        assertThat(list.get(0).dockerComposeRaw()).isNull();
        assertThat(list.get(0).status()).isNull();
        assertThat(list.get(0).serverStatus()).isNull();
        assertThatThrownBy(list::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void sendsOneClickPlacementOptionsUrlsAndTagsWithoutComposeOrImplicitDeployment() {
        server.stubFor(post("/api/v1/services").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"uuid\":\"stack\",\"domains\":[\"https://example.test\"]}")));
        var request = creation().environmentName("Production West").destinationUuid("destination")
                .name("Workflow").description("").connectToDockerNetwork(false)
                .containerLabelEscapeEnabled(false).redactAllEnvValuesInLogs(true)
                .urls(List.of(new ServiceContainerUrl("n8n", "https://example.test")))
                .tags(List.of("automation")).build();

        var result = client().services().create(request);

        assertThat(result.uuid()).isEqualTo("stack");
        assertThat(result.domains()).containsExactly("https://example.test");
        assertThatThrownBy(() -> result.domains().add("other")).isInstanceOf(UnsupportedOperationException.class);
        server.verify(postRequestedFor(urlEqualTo("/api/v1/services")).withRequestBody(equalToJson("""
                {"type":"n8n","project_uuid":"project","server_uuid":"server","environment_uuid":"environment",
                 "environment_name":"Production West","destination_uuid":"destination","name":"Workflow",
                 "description":"","instant_deploy":false,"force_domain_override":false,
                 "connect_to_docker_network":false,"is_container_label_escape_enabled":false,
                 "redact_all_env_values_in_logs":true,"urls":[{"name":"n8n","url":"https://example.test"}],
                 "tags":["automation"]}
                """)));
    }

    @Test
    void sendsComposeExactlyOnceEncodedWithExplicitDeploymentAndEmptyCollections() {
        server.stubFor(post("/api/v1/services").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody(response("create"))));
        var request = CreateServiceRequest.dockerCompose("c2VydmljZXM6IHt9").projectUuid("project")
                .serverUuid("server").environmentName("production").instantDeploy(true).forceDomainOverride(true)
                .urls(List.of()).tags(List.of()).build();

        client().services().create(request);

        server.verify(postRequestedFor(urlEqualTo("/api/v1/services")).withRequestBody(equalToJson("""
                {"docker_compose_raw":"c2VydmljZXM6IHt9","project_uuid":"project","server_uuid":"server",
                 "environment_name":"production","instant_deploy":true,"force_domain_override":true,
                 "urls":[],"tags":[]}
                """)));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void sendsAllDeletionChoicesAndLifecycleOptionsExplicitly(boolean enabled) {
        for (String operation : List.of("delete", "stop", "restart")) {
            server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(okJson(response(operation))));
        }
        var services = client().services();

        services.delete("stack", new DeleteServiceOptions(enabled, enabled, enabled, enabled, enabled));
        services.stop("stack", new StopServiceOptions(enabled));
        services.restart("stack", new RestartServiceOptions(enabled));

        String flag = Boolean.toString(enabled);
        server.verify(deleteRequestedFor(urlPathEqualTo("/api/v1/services/stack"))
                .withQueryParam("delete_volumes", equalTo(flag))
                .withQueryParam("delete_configurations", equalTo(flag))
                .withQueryParam("delete_connected_networks", equalTo(flag))
                .withQueryParam("docker_cleanup", equalTo(flag))
                .withQueryParam("delete_backups", equalTo(flag))
                .withQueryParam("delete_from_coolify_only", absent()));
        server.verify(postRequestedFor(urlPathEqualTo(path("stop")))
                .withQueryParam("docker_cleanup", equalTo(flag)));
        server.verify(postRequestedFor(urlPathEqualTo(path("restart"))).withQueryParam("latest", equalTo(flag)));
    }

    @Test
    void defaultLifecycleCallsOverrideCleanupAndLatestDefaults() {
        server.stubFor(post(urlPathEqualTo(path("stop"))).willReturn(okJson(response("stop"))));
        server.stubFor(post(urlPathEqualTo(path("restart"))).willReturn(okJson(response("restart"))));

        var services = client().services();
        services.stop("stack");
        services.restart("stack");

        server.verify(postRequestedFor(urlPathEqualTo(path("stop")))
                .withQueryParam("docker_cleanup", equalTo("false")));
        server.verify(postRequestedFor(urlPathEqualTo(path("restart"))).withQueryParam("latest", equalTo("false")));
    }

    @Test
    void handlesHiddenAndDisclosedVariablesWithoutPrintingSecrets() {
        server.stubFor(get(path("envList")).willReturn(okJson("""
                [{"uuid":"locked","key":"SECRET","is_shown_once":true,"is_literal":false,"is_multiline":true,
                  "is_shared":false,"version":"4.0","comment":"private"},
                 {"uuid":"visible","key":"KEY","value":"stored-secret","real_value":"resolved-secret"}]
                """)));

        var result = client().services().environmentVariables().list("stack");

        assertThat(result.get(0).value()).isNull();
        assertThat(result.get(0).realValue()).isNull();
        assertThat(result.get(0).isShownOnce()).isTrue();
        assertThat(result.get(0).isLiteral()).isFalse();
        assertThat(result.get(0).isMultiline()).isTrue();
        assertThat(result.get(0).isShared()).isFalse();
        assertThat(result.get(0).version()).isEqualTo("4.0");
        assertThat(result.get(1).value()).isEqualTo("stored-secret");
        assertThat(result.get(1).realValue()).isEqualTo("resolved-secret");
        assertThat(result.get(1).isShownOnce()).isNull();
        assertThat(result.toString()).doesNotContain("stored-secret", "resolved-secret", "private", "SECRET");
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void preservesOmittedNullAndFalseVariableValuesWithoutApplicationFlags() {
        server.stubFor(post(path("envCreate")).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody(response("envCreate"))));
        server.stubFor(patch(path("envUpdate")).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody(response("envUpdate"))));
        var variables = client().services().environmentVariables();

        variables.create("stack", ServiceEnvironmentVariableRequest.builder(" KEY WITH SPACES ").build());
        variables.update("stack", ServiceEnvironmentVariableRequest.builder("KEY").value(null).comment(null)
                .literal(false).multiline(false).shownOnce(false).build());

        server.verify(postRequestedFor(urlEqualTo(path("envCreate")))
                .withRequestBody(equalToJson("{\"key\":\" KEY WITH SPACES \"}")));
        server.verify(patchRequestedFor(urlEqualTo(path("envUpdate"))).withRequestBody(equalToJson("""
                {"key":"KEY","value":null,"comment":null,"is_literal":false,
                 "is_multiline":false,"is_shown_once":false}
                """)));
    }

    @Test
    void preservesBulkOrderDuplicatesEmptyValuesAndNewlines() {
        server.stubFor(patch(path("envBulk")).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("[{\"uuid\":\"variable\"},{\"uuid\":\"variable\"}]")));
        var items = List.of(ServiceEnvironmentVariableRequest.builder("KEY").value("").comment("").build(),
                ServiceEnvironmentVariableRequest.builder("KEY").value("line1\nline2").literal(true)
                        .multiline(true).shownOnce(true).build());

        var result = client().services().environmentVariables().upsertAll("stack", items);

        assertThat(result).hasSize(2);
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        server.verify(patchRequestedFor(urlEqualTo(path("envBulk"))).withRequestBody(equalToJson("""
                {"data":[{"key":"KEY","value":"","comment":""},
                         {"key":"KEY","value":"line1\\nline2","is_literal":true,
                          "is_multiline":true,"is_shown_once":true}]}
                """)));
    }

    @Test
    void encodesServiceAndVariableIdentifiersAsIndividualSegments() {
        String encoded = "/api/v1/services/a%2Fb%3Fc%23d%25%C3%A7/envs/v%2Fx%3Fy";
        server.stubFor(request("DELETE", urlEqualTo(encoded)).willReturn(okJson(response("envDelete"))));

        client().services().environmentVariables().delete("a/b?c#d%ç", "v/x?y");

        server.verify(deleteRequestedFor(urlEqualTo(encoded)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\nb", "a\u00a0b", "a\u0000b"})
    void rejectsInvalidServiceAndVariableIdentifiersBeforeHttp(String invalid) {
        CoolifyClient client = client();
        for (String operation : OPERATIONS) {
            if (!List.of("list", "create").contains(operation)) {
                assertThatIllegalArgumentException().isThrownBy(() -> invoke(client, operation, invalid));
            }
        }
        assertThatIllegalArgumentException().isThrownBy(() ->
                client.services().environmentVariables().delete("stack", invalid));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsMissingRequestsOptionsAndInvalidBatchesBeforeHttp() {
        var services = client().services();
        var variables = services.environmentVariables();
        assertThatIllegalArgumentException().isThrownBy(() -> services.create(null));
        assertThatIllegalArgumentException().isThrownBy(() -> services.stop("stack", null));
        assertThatIllegalArgumentException().isThrownBy(() -> services.restart("stack", null));
        assertThatIllegalArgumentException().isThrownBy(() -> services.delete("stack", null));
        assertThatIllegalArgumentException().isThrownBy(() -> variables.create("stack", null));
        assertThatIllegalArgumentException().isThrownBy(() -> variables.update("stack", null));
        assertThatIllegalArgumentException().isThrownBy(() -> variables.upsertAll("stack", null));
        assertThatIllegalArgumentException().isThrownBy(() -> variables.upsertAll("stack", List.of()));
        assertThatIllegalArgumentException().isThrownBy(() ->
                variables.upsertAll("stack", Arrays.asList((ServiceEnvironmentVariableRequest) null)));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    private static Stream<Arguments> apiErrors() {
        return operations().flatMap(operation -> IntStream.of(400, 401, 403, 404, 409, 422, 429, 500)
                .mapToObj(code -> Arguments.of(operation, code)));
    }

    @ParameterizedTest
    @MethodSource("apiErrors")
    void preservesHttpErrorsWithoutLeakingBodiesOrRetrying(String operation, int code) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(code).withHeader("Content-Type", "application/json").withHeader("Retry-After", "0")
                .withBody("{\"message\":\"remote-secret\"}")));

        assertThatThrownBy(() -> invoke(client(), operation, "stack"))
                .isInstanceOfSatisfying(CoolifyApiException.class, error -> {
                    assertThat(error.statusCode()).isEqualTo(code);
                    assertThat(error.toString()).doesNotContain("remote-secret", TOKEN);
                    assertThat(error.getCause()).isNull();
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> wrongStatuses() {
        return operations().flatMap(operation -> IntStream.of(status(operation) == 200 ? 201 : 200, 202, 204, 302)
                .mapToObj(code -> Arguments.of(operation, code)));
    }

    @ParameterizedTest
    @MethodSource("wrongStatuses")
    void rejectsUnexpectedSuccessCodesAndDoesNotFollowRedirects(String operation, int code) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(code).withHeader("Location", server.baseUrl() + "/redirected")
                .withHeader("Content-Type", "application/json").withBody(response(operation))));

        assertThatThrownBy(() -> invoke(client(), operation, "stack")).isInstanceOf(CoolifyApiException.class);
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> malformedBodies() {
        return operations().flatMap(operation -> Stream.of("null", "\"secret\"", "{bad", "{} {}")
                .map(body -> Arguments.of(operation, body)));
    }

    @ParameterizedTest
    @MethodSource("malformedBodies")
    void rejectsMalformedBodiesWithSafeSerializationErrors(String operation, String body) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody(body)));

        assertThatThrownBy(() -> invoke(client(), operation, "stack"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause()
                .hasMessageNotContaining("secret");
    }

    @ParameterizedTest
    @MethodSource("operations")
    void rejectsNonJsonResponses(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "text/html").withBody(response(operation))));

        assertThatThrownBy(() -> invoke(client(), operation, "stack")).isInstanceOf(CoolifySerializationException.class);
    }

    private static Stream<Arguments> invalidAcknowledgements() {
        return Stream.of(
                Arguments.of("create", "{}"),
                Arguments.of("create", "{\"uuid\":\"stack\"}"),
                Arguments.of("create", "{\"uuid\":\"stack\",\"domains\":null}"),
                Arguments.of("create", "{\"uuid\":\"stack\",\"domains\":[null]}"),
                Arguments.of("create", "{\"uuid\":\"stack\",\"domains\":[1]}"),
                Arguments.of("envCreate", "{}"),
                Arguments.of("envUpdate", "{\"uuid\":\" \"}"),
                Arguments.of("envBulk", "[]"),
                Arguments.of("envBulk", "[{}]"),
                Arguments.of("start", "{}"),
                Arguments.of("stop", "{\"message\":null}"),
                Arguments.of("restart", "{\"message\":4}"),
                Arguments.of("delete", "{\"message\":\" \"}"),
                Arguments.of("envDelete", "[]"),
                Arguments.of("list", "{}"),
                Arguments.of("envList", "[null]"),
                Arguments.of("get", "{\"server_status\":\"true\"}"),
                Arguments.of("get", "{\"environment_id\":1.5}"),
                Arguments.of("get", "{\"status\":123}"),
                Arguments.of("envList", "[{\"value\":123}]"));
    }

    @ParameterizedTest
    @MethodSource("invalidAcknowledgements")
    void rejectsInvalidEnvelopesAndKnownFieldTypes(String operation, String body) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withHeader("Content-Type", "application/json").withBody(body)));

        assertThatThrownBy(() -> invoke(client(), operation, "stack"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause();
    }

    @ParameterizedTest
    @MethodSource("writes")
    void timesOutWritesAfterSeparateHttpsPreparationWithoutExtraSdkAttempts(String operation) {
        server.stubFor(get(path("get")).willReturn(okJson("{}")));
        client().services().get("stack");
        CoolifyClient shortDeadlineClient = client(Duration.ofMillis(500));
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(status(operation)).withFixedDelay(2000).withHeader("Content-Type", "application/json")
                .withBody(response(operation))));

        assertThatThrownBy(() -> invoke(shortDeadlineClient, operation, "stack"))
                .isInstanceOf(CoolifyConnectionException.class).hasCauseInstanceOf(HttpTimeoutException.class);
        assertThat(server.getAllServeEvents()).extracting(event -> event.getRequest().getMethod().getName())
                .containsExactlyInAnyOrder("GET", method(operation));
    }

    @Test
    void sharesOneResourceAcrossConcurrentLookupsWithoutMixingIdentifiers() throws Exception {
        var services = client().services();
        for (int index = 0; index < 6; index++) {
            server.stubFor(get("/api/v1/services/stack-" + index)
                    .willReturn(okJson("{\"uuid\":\"stack-" + index + "\"}")));
        }
        var executor = Executors.newFixedThreadPool(3);
        try {
            var tasks = IntStream.range(0, 6).mapToObj(index ->
                    executor.submit(() -> services.get("stack-" + index))).toList();
            for (int index = 0; index < tasks.size(); index++) {
                assertThat(tasks.get(index).get(10, TimeUnit.SECONDS).uuid()).isEqualTo("stack-" + index);
                server.verify(1, getRequestedFor(urlEqualTo("/api/v1/services/stack-" + index)));
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
