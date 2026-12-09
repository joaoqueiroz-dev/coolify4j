package dev.joaoqueiroz.coolify4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.environment.CreateEnvironmentRequest;
import dev.joaoqueiroz.coolify4j.resource.environment.CreateEnvironmentResponse;
import dev.joaoqueiroz.coolify4j.resource.environment.DeleteEnvironmentResponse;
import dev.joaoqueiroz.coolify4j.resource.environment.Environment;
import dev.joaoqueiroz.coolify4j.resource.environment.UpdateEnvironmentRequest;
import dev.joaoqueiroz.coolify4j.resource.environment.UpdateEnvironmentResponse;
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
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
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
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnvironmentsHttpTest {
    private static final String TOKEN = "42|environment-test-secret";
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
        return new CoolifyClient(CoolifyClient.builder().baseUrl(server.baseUrl())
                .apiToken(TOKEN).requestTimeout(timeout), fixture.httpClient());
    }

    @Test
    void listsControllerMetadataIncludingUuidDespiteSchemaOmission() {
        server.stubFor(get("/api/v1/projects/proj/environments").willReturn(okJson(
                "[{\"id\":4,\"uuid\":\"env-id\",\"name\":\"staging\",\"future\":true}]")));
        CoolifyClient client = client();
        var environments = client.environments().list("proj");
        assertThat(environments).containsExactly(new Environment(4L, "env-id", "staging", null));
        assertThatThrownBy(environments::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(client.environments()).isSameAs(client.environments());
        server.verify(1, getRequestedFor(urlEqualTo("/api/v1/projects/proj/environments"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void acceptsAnEmptyList() {
        server.stubFor(get("/api/v1/projects/proj/environments").willReturn(okJson("[]")));
        assertThat(client().environments().list("proj")).isEmpty();
    }

    @Test
    void getsMetadataUsingTheAsymmetricReadPathAndIgnoresNestedResources() {
        server.stubFor(get("/api/v1/projects/proj/staging").willReturn(okJson("""
                {"id":4,"uuid":"env-id","name":"staging","description":"Stage",
                 "project_id":1,"created_at":"unspecified-format",
                 "applications":[{"uuid":"app","sensitive_field":"remote-secret"}]}
                """)));
        assertThat(client().environments().get("proj", "staging"))
                .isEqualTo(new Environment(4L, "env-id", "staging", "Stage"));
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    @Test
    void createsWithNameOnlyAndReturnsUuid() {
        server.stubFor(post("/api/v1/projects/proj/environments").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\"}")));
        assertThat(client().environments().create("proj", new CreateEnvironmentRequest("Stage Blue")))
                .isEqualTo(new CreateEnvironmentResponse("created"));
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/projects/proj/environments"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("{\"name\":\"Stage Blue\"}")));
    }

    @Test
    void updatesSuppliedFieldsWithStatus200WithoutSendingOmittedName() {
        server.stubFor(patch("/api/v1/projects/proj/environments/staging").willReturn(okJson(
                "{\"uuid\":\"env-id\",\"name\":\"staging\",\"description\":null}")));
        assertThat(client().environments().update("proj", "staging",
                UpdateEnvironmentRequest.builder().description(null).build()))
                .isEqualTo(new UpdateEnvironmentResponse("env-id", "staging", null));
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/projects/proj/environments/staging"))
                .withRequestBody(equalToJson("{\"description\":null}")));
    }

    @Test
    void updatesNameWithoutSendingOmittedDescription() {
        server.stubFor(patch("/api/v1/projects/proj/environments/staging").willReturn(okJson(
                "{\"uuid\":\"env-id\",\"name\":\"blue\",\"description\":\"Existing\"}")));
        client().environments().update("proj", "staging",
                UpdateEnvironmentRequest.builder().name("Blue").build());
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/projects/proj/environments/staging"))
                .withRequestBody(equalToJson("{\"name\":\"Blue\"}")));
    }

    @Test
    void sendsBothKeysAndExplicitNullNameWithoutLocalNormalization() {
        server.stubFor(patch("/api/v1/projects/proj/environments/staging").willReturn(okJson(
                "{\"uuid\":\"env-id\",\"name\":\"\",\"description\":\"Updated\"}")));
        client().environments().update("proj", "staging",
                UpdateEnvironmentRequest.builder().name(null).description("Updated").build());
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/projects/proj/environments/staging"))
                .withRequestBody(equalToJson("{\"name\":null,\"description\":\"Updated\"}")));
    }

    @Test
    void deletesWithoutBodyAndWithoutOrchestratingResourceCleanup() {
        server.stubFor(delete("/api/v1/projects/proj/environments/staging")
                .willReturn(okJson("{\"message\":\"Environment deleted.\"}")));
        assertThat(client().environments().delete("proj", "staging"))
                .isEqualTo(new DeleteEnvironmentResponse("Environment deleted."));
        server.verify(1, deleteRequestedFor(urlEqualTo("/api/v1/projects/proj/environments/staging"))
                .withHeader("Content-Type", absent()));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    private static String method(String operation) {
        return switch (operation) {
            case "create" -> "POST";
            case "update" -> "PATCH";
            case "delete" -> "DELETE";
            default -> "GET";
        };
    }

    private static String path(String operation) {
        return switch (operation) {
            case "list", "create" -> "/api/v1/projects/proj/environments";
            case "get" -> "/api/v1/projects/proj/staging";
            default -> "/api/v1/projects/proj/environments/staging";
        };
    }

    private Object invoke(CoolifyClient client, String operation, String project, String environment) {
        return switch (operation) {
            case "list" -> client.environments().list(project);
            case "get" -> client.environments().get(project, environment);
            case "create" -> client.environments().create(project, new CreateEnvironmentRequest("New stage"));
            case "update" -> client.environments().update(project, environment,
                    UpdateEnvironmentRequest.builder().name("New stage").build());
            case "delete" -> client.environments().delete(project, environment);
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    private static Stream<Arguments> failures() {
        return Stream.of("list", "get", "create", "update", "delete").flatMap(operation ->
                java.util.stream.IntStream.of(400, 401, 403, 404, 409, 422, 429, 500)
                        .mapToObj(status -> Arguments.of(operation, status)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesFailureStatusAndDoesNotRetry(String operation, int status) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(status).withBody("remote-secret " + TOKEN)));
        assertThatThrownBy(() -> invoke(client(), operation, "proj", "staging"))
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain(TOKEN, "remote-secret");
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "create", "update", "delete"})
    void rejectsUnexpectedSuccessStatuses(String operation) {
        int wrongStatus = operation.equals("create") ? 200 : 201;
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(wrongStatus)));
        assertThatThrownBy(() -> invoke(client(), operation, "proj", "staging"))
                .isInstanceOf(CoolifyApiException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"get", "update", "delete"})
    void encodesSpacesUnicodeAndReservedCharactersInNames(String operation) {
        String encoded = "Stage%20%2F%20a%3F%23%25%C3%A9";
        String prefix = operation.equals("get") ? "/api/v1/projects/proj/" : "/api/v1/projects/proj/environments/";
        String body = operation.equals("delete") ? "{\"message\":\"Deleted\"}" : "{\"uuid\":\"env-id\"}";
        server.stubFor(request(method(operation), urlEqualTo(prefix + encoded)).willReturn(okJson(body)));
        invoke(client(), operation, "proj", "Stage / a?#%é");
        assertThat(server.getAllServeEvents().get(0).getRequest().getUrl()).isEqualTo(prefix + encoded);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n"})
    void validatesProjectForAllOperationsBeforeSending(String project) {
        for (String operation : new String[]{"list", "get", "create", "update", "delete"}) {
            assertThatIllegalArgumentException().isThrownBy(() -> invoke(client(), operation, project, "stage"));
        }
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a\n", "a\t", "\u00a0"})
    void validatesEnvironmentNamesBeforeSending(String environment) {
        for (String operation : new String[]{"get", "update", "delete"}) {
            assertThatIllegalArgumentException().isThrownBy(() -> invoke(client(), operation, "proj", environment));
        }
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsNullRequestsBeforeSending() {
        assertThatIllegalArgumentException().isThrownBy(() -> client().environments().create("proj", null));
        assertThatIllegalArgumentException().isThrownBy(() -> client().environments().update("proj", "stage", null));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "create", "update", "delete"})
    void rejectsMalformedResponsesWithoutExposingRemoteValues(String operation) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(operation.equals("create") ? 201 : 200)
                        .withHeader("Content-Type", "application/json").withBody("{remote-secret")));
        assertThatThrownBy(() -> invoke(client(), operation, "proj", "staging"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause()
                .hasMessageNotContaining("remote-secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "update", "delete"})
    void requiresWriteAcknowledgements(String operation) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(operation.equals("create") ? 201 : 200)
                        .withHeader("Content-Type", "application/json").withBody("{}")));
        assertThatThrownBy(() -> invoke(client(), operation, "proj", "staging"))
                .isInstanceOf(CoolifySerializationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "create", "update", "delete"})
    void neverFollowsRedirects(String operation) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(307).withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), operation, "proj", "staging"))
                .isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "update", "delete"})
    void appliesTimeoutsWithoutRepeatingWrites(String operation) {
        server.stubFor(get("/api/v1/projects/proj/environments").willReturn(okJson("[]")));
        client().environments().list("proj");
        CoolifyClient client = client(Duration.ofMillis(500));
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(operation.equals("create") ? 201 : 200).withFixedDelay(2000)));
        assertThatThrownBy(() -> invoke(client, operation, "proj", "staging"))
                .isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(java.net.http.HttpTimeoutException.class);
        assertThat(server.getAllServeEvents().stream().filter(event ->
                event.getRequest().getMethod().getName().equals(method(operation))).count()).isEqualTo(1);
    }
}
