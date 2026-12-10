package dev.joaoqueiroz.coolify4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.deployment.CancelPreviousDeployments;
import dev.joaoqueiroz.coolify4j.resource.deployment.Deployment;
import dev.joaoqueiroz.coolify4j.resource.deployment.TriggerDeploymentRequest;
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
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.request;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeploymentsHttpTest {
    private static final String TOKEN = "42|deployment-test-secret";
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

    @Test
    void listsActiveMetadataAndPreservesUnknownStatusWithRedactedLogRepresentations() {
        server.stubFor(get("/api/v1/deployments").willReturn(okJson("""
                [{"id":3,"deployment_uuid":"dep-id","application_id":"8","server_id":2,
                  "status":"future-state","commit":"abc","logs":"remote-secret",
                  "configuration_snapshot":{"secret":"hidden"},"future_field":true}]
                """)));
        CoolifyClient client = client();
        var list = client.deployments().list();
        assertThat(list).containsExactly(new Deployment(3L, "dep-id", "future-state", "abc", 2L, "8",
                "remote-secret", null, null, null, null));
        assertThatThrownBy(list::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(client.deployments()).isSameAs(client.deployments());
        assertThat(list.get(0).toString()).doesNotContain("remote-secret", "hidden");
        server.verify(1, getRequestedFor(urlEqualTo("/api/v1/deployments"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void getsExecutionMetadataWithSnakeCaseMapping() {
        server.stubFor(get("/api/v1/deployments/dep-id").willReturn(okJson(
                "{\"deployment_uuid\":\"dep-id\",\"status\":\"finished\"}")));
        assertThat(client().deployments().get("dep-id"))
                .isEqualTo(new Deployment(null, "dep-id", "finished", null, null, null));
    }

    @Test
    void getsOneImmutableHistoryPageWithTotalCountAndExplicitPagination() {
        server.stubFor(get(urlPathEqualTo("/api/v1/deployments/applications/app-id")).willReturn(okJson("""
                {"count":50,"deployments":[{"deployment_uuid":"dep-id","status":"queued","application_id":"8"}]}
                """)));
        var page = client().deployments().listForApplication("app-id", 20, 5);
        assertThat(page.count()).isEqualTo(50L);
        assertThat(page.deployments()).containsExactly(new Deployment(null, "dep-id", "queued", null, null, "8"));
        assertThatThrownBy(page.deployments()::clear).isInstanceOf(UnsupportedOperationException.class);
        server.verify(1, getRequestedFor(urlPathEqualTo("/api/v1/deployments/applications/app-id"))
                .withQueryParam("skip", equalTo("20")).withQueryParam("take", equalTo("5")));
    }

    @Test
    void sendsHistoryDefaultsAndAllowsEmptyPageWithNonzeroTotal() {
        server.stubFor(get(urlPathEqualTo("/api/v1/deployments/applications/app-id"))
                .willReturn(okJson("{\"count\":50,\"deployments\":[]}")));
        assertThat(client().deployments().listForApplication("app-id").deployments()).isEmpty();
        server.verify(1, getRequestedFor(urlPathEqualTo("/api/v1/deployments/applications/app-id"))
                .withQueryParam("skip", equalTo("0")).withQueryParam("take", equalTo("10")));
    }

    @Test
    void triggersOneResourceUsingSafeDefaultsAndPreservesMixedOutcomes() {
        server.stubFor(post("/api/v1/deploy").willReturn(okJson("""
                {"deployments":[
                  {"message":"Queued","resource_uuid":"app-id","deployment_uuid":"dep-id"},
                  {"message":"Not permitted or service started","resource_uuid":"other-id"}]}
                """)));
        var result = client().deployments().trigger("app-id");
        assertThat(result.deployments()).hasSize(2);
        assertThat(result.deployments().get(0).hasDeploymentUuid()).isTrue();
        assertThat(result.deployments().get(1).hasDeploymentUuid()).isFalse();
        assertThat(result.deployments().get(1).message()).isEqualTo("Not permitted or service started");
        assertThatThrownBy(result.deployments()::clear).isInstanceOf(UnsupportedOperationException.class);
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/deploy"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("{\"uuid\":\"app-id\",\"force\":false,\"cancel_previous\":\"none\"}")));
    }

    @Test
    void sendsMultipleUuidsPreviewAndExplicitPreviousCancellationPolicy() {
        server.stubFor(post("/api/v1/deploy").willReturn(okJson(
                "{\"deployments\":[{\"resource_uuid\":\"app-id\",\"deployment_uuid\":\"existing-id\"}]}")));
        var request = TriggerDeploymentRequest.builder().resourceUuids(java.util.List.of("app-id", "other-id"))
                .force(true).pullRequestId(12).dockerTag("preview-12")
                .cancelPrevious(CancelPreviousDeployments.BUILDING).build();
        assertThat(client().deployments().trigger(request).deployments().get(0).deploymentUuid())
                .isEqualTo("existing-id");
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/deploy")).withRequestBody(equalToJson("""
                {"uuid":"app-id,other-id","force":true,"pull_request_id":12,
                 "docker_tag":"preview-12","cancel_previous":"building"}
                """)));
    }

    @Test
    void normalizesTagDetailsWithoutAssigningMessagesToResources() {
        server.stubFor(post("/api/v1/deploy").willReturn(okJson(
                "{\"message\":[\"Application queued\",\"Service started\"]," +
                        "\"details\":[{\"resource_uuid\":\"app-id\",\"deployment_uuid\":\"dep-id\"}]}")));
        var result = client().deployments().trigger(TriggerDeploymentRequest.builder()
                .tags(java.util.List.of("Stage Blue", "Production")).cancelPrevious(CancelPreviousDeployments.QUEUED).build());
        assertThat(result.deployments().get(0).hasDeploymentUuid()).isTrue();
        assertThat(result.deployments().get(0).message()).isNull();
        assertThat(result.messages()).containsExactly("Application queued", "Service started");
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/deploy")).withRequestBody(equalToJson(
                "{\"tag\":\"Stage Blue,Production\",\"force\":false,\"cancel_previous\":\"queued\"}")));
    }

    @Test
    void preservesTagMessagesWhenNoExecutionDetailsAreReturned() {
        server.stubFor(post("/api/v1/deploy").willReturn(okJson("{\"message\":[\"Service started\"]}")));
        var response = client().deployments().trigger(TriggerDeploymentRequest.builder().tag("services").build());
        assertThat(response.deployments()).isEmpty();
        assertThat(response.messages()).containsExactly("Service started");
    }

    @Test
    void sendsBodylessCancellationAndPreservesReturnedStatus() {
        server.stubFor(post("/api/v1/deployments/dep-id/cancel").willReturn(okJson(
                "{\"message\":\"Cancellation accepted\",\"deployment_uuid\":\"dep-id\"," +
                        "\"status\":\"future-cancel-status\"}")));
        var result = client().deployments().cancel("dep-id");
        assertThat(result.deploymentUuid()).isEqualTo("dep-id");
        assertThat(result.status()).isEqualTo("future-cancel-status");
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/deployments/dep-id/cancel"))
                .withHeader("Content-Type", absent()));
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    private static String method(String operation) {
        return operation.equals("trigger") || operation.equals("cancel") ? "POST" : "GET";
    }

    private static String path(String operation) {
        return switch (operation) {
            case "list" -> "/api/v1/deployments";
            case "get" -> "/api/v1/deployments/dep-id";
            case "history" -> "/api/v1/deployments/applications/app-id";
            case "trigger" -> "/api/v1/deploy";
            case "cancel" -> "/api/v1/deployments/dep-id/cancel";
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    private Object invoke(CoolifyClient client, String operation) {
        return switch (operation) {
            case "list" -> client.deployments().list();
            case "get" -> client.deployments().get("dep-id");
            case "history" -> client.deployments().listForApplication("app-id");
            case "trigger" -> client.deployments().trigger("app-id");
            case "cancel" -> client.deployments().cancel("dep-id");
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    private static Stream<Arguments> failures() {
        return Stream.of("list", "get", "history", "trigger", "cancel").flatMap(operation ->
                java.util.stream.IntStream.of(400, 401, 403, 404, 422, 429, 500)
                        .mapToObj(status -> Arguments.of(operation, status)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesHttpStatusAndDoesNotRetryOrExposeErrors(String operation, int status) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(status).withHeader("Retry-After", "60")
                        .withBody("remote-secret " + TOKEN)));
        assertThatThrownBy(() -> invoke(client(), operation))
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain("remote-secret", TOKEN);
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "history", "trigger", "cancel"})
    void rejectsUnexpectedSuccessStatusAndMalformedJson(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(201)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifyApiException.class);
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation)))
                .willReturn(okJson("{remote-secret")));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("remote-secret");
    }

    private static Stream<Arguments> invalidEnvelopes() {
        return Stream.of(
                Arguments.of("history", "{}"),
                Arguments.of("history", "{\"count\":-1,\"deployments\":[]}"),
                Arguments.of("history", "{\"count\":1,\"deployments\":[null]}"),
                Arguments.of("history", "{\"count\":\"bad\",\"deployments\":[]}"),
                Arguments.of("trigger", "{}"),
                Arguments.of("trigger", "{\"deployments\":[{}]}"),
                Arguments.of("trigger", "{\"deployments\":[null]}"),
                Arguments.of("cancel", "{\"message\":\"ok\",\"status\":\"cancelled\"}"));
    }

    @ParameterizedTest
    @MethodSource("invalidEnvelopes")
    void rejectsMissingOrIncompatibleOutcomeData(String operation, String body) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(okJson(body)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "history", "trigger", "cancel"})
    void blocksRedirects(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(307).withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"trigger", "cancel"})
    void appliesTimeoutWithoutRepeatingMutations(String operation) {
        server.stubFor(get("/api/v1/deployments").willReturn(okJson("[]")));
        client().deployments().list();
        CoolifyClient client = client(Duration.ofMillis(500));
        server.stubFor(post(path(operation)).willReturn(aResponse().withStatus(200).withFixedDelay(2000)));
        assertThatThrownBy(() -> invoke(client, operation)).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(java.net.http.HttpTimeoutException.class);
        server.verify(1, postRequestedFor(urlEqualTo(path(operation))));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n"})
    void rejectsInvalidIdentifiersBeforeSending(String uuid) {
        assertThatIllegalArgumentException().isThrownBy(() -> client().deployments().get(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> client().deployments().cancel(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> client().deployments().listForApplication(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> client().deployments().trigger(uuid));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsInvalidPaginationAndNullTriggerBeforeSending() {
        assertThatIllegalArgumentException().isThrownBy(() -> client().deployments().listForApplication("app", -1, 10));
        assertThatIllegalArgumentException().isThrownBy(() -> client().deployments().listForApplication("app", 0, 0));
        assertThatIllegalArgumentException().isThrownBy(() ->
                client().deployments().trigger((TriggerDeploymentRequest) null));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void encodesHistoryAndCancellationIdentifiersWithoutChangingEndpointOrigin() {
        server.stubFor(get(urlPathEqualTo("/api/v1/deployments/applications/a%2Fb%3F%23"))
                .willReturn(okJson("{\"count\":0,\"deployments\":[]}")));
        client().deployments().listForApplication("a/b?#");
        server.stubFor(post("/api/v1/deployments/a%2Fb%3F%23/cancel").willReturn(okJson(
                "{\"message\":\"ok\",\"deployment_uuid\":\"dep\",\"status\":\"cancelled\"}")));
        client().deployments().cancel("a/b?#");
        assertThat(server.getAllServeEvents()).hasSize(2);
    }
}
