package dev.joaoqueiroz.coolify4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationRedirect;
import dev.joaoqueiroz.coolify4j.resource.application.preview.ApplicationPreviews;
import dev.joaoqueiroz.coolify4j.resource.application.preview.CreatePreviewRequest;
import dev.joaoqueiroz.coolify4j.resource.application.preview.PreviewComposeDomainRequest;
import dev.joaoqueiroz.coolify4j.resource.application.preview.PreviewGitType;
import dev.joaoqueiroz.coolify4j.resource.application.preview.UpdatePreviewDomainsRequest;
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

class ApplicationPreviewsHttpTest {
    private static final String ROOT = "/api/v1/applications/app/previews";
    private static final String PREVIEW = """
            {"uuid":"preview-uuid","pull_request_id":42,"pull_request_html_url":"https://git.example/pull/42",
             "git_type":"future-provider","status":"future-status","domains":"https://pr.example",
             "docker_compose_domains":[{"name":"web","domain":"https://pr.example","redirect":"future-policy"}],
             "domain_port_overrides":{"https://pr.example":3000,"https://other.example":"8080"},
             "docker_registry_image_tag":"pr-42","last_online_at":null,
             "created_at":"2026-01-01T10:11:12.123Z","updated_at":"server-date","future":true}
            """;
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
                .apiToken("preview-test-token").requestTimeout(timeout), fixture.httpClient());
    }

    @Test
    void listsAndGetsMetadataWithoutInventingMissingPropertiesOrFutureValues() {
        server.stubFor(get(ROOT).willReturn(okJson("[" + PREVIEW + ",{},"
                + "{\"domain_port_overrides\":[],\"docker_compose_domains\":[]}]")));
        server.stubFor(get(ROOT + "/42").willReturn(okJson(PREVIEW)));
        var client = client();
        var previews = client.applications().previews();

        assertThat(previews).isSameAs(client.applications().previews());
        var values = previews.list("app");
        assertThat(values).hasSize(3);
        var first = values.get(0);
        assertThat(first).isEqualTo(previews.get("app", 42));
        assertThat(first.uuid()).isEqualTo("preview-uuid");
        assertThat(first.pullRequestId()).isEqualTo(42);
        assertThat(first.gitType()).isEqualTo("future-provider");
        assertThat(first.status()).isEqualTo("future-status");
        assertThat(first.pullRequestHtmlUrl()).isEqualTo("https://git.example/pull/42");
        assertThat(first.domains()).isEqualTo("https://pr.example");
        assertThat(first.dockerComposeDomains().get(0).redirect()).isEqualTo("future-policy");
        assertThat(first.domainPortOverrides()).containsEntry("https://pr.example", 3000)
                .containsEntry("https://other.example", 8080);
        assertThat(first.dockerRegistryImageTag()).isEqualTo("pr-42");
        assertThat(first.lastOnlineAt()).isNull();
        assertThat(first.createdAt()).isEqualTo("2026-01-01T10:11:12.123Z");
        assertThat(first.updatedAt()).isEqualTo("server-date");
        assertThat(values.get(1).pullRequestId()).isNull();
        assertThat(values.get(1).domainPortOverrides()).isNull();
        assertThat(values.get(1).dockerComposeDomains()).isNull();
        assertThat(values.get(2).domainPortOverrides()).isEmpty();
        assertThat(values.get(2).dockerComposeDomains()).isEmpty();
        assertThatThrownBy(values::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(first.domainPortOverrides()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(first.dockerComposeDomains()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(first.toString()).doesNotContain("git.example", "pr.example", "pr-42", "server-date");
        assertThat(first.dockerComposeDomains().toString()).doesNotContain("pr.example", "future-policy");
        server.verify(getRequestedFor(urlEqualTo(ROOT)).withHeader("Accept", equalTo("application/json"))
                .withHeader("Authorization", equalTo("Bearer preview-test-token")));
    }

    @Test
    void encodesTheApplicationAsOnePathSegmentAndUsesMaximumPositivePreviewId() {
        String path = "/api/v1/applications/app%2Fpart%3Fx%23%25/previews/2147483647";
        server.stubFor(get(path).willReturn(okJson("{}")));

        client().applications().previews().get("app/part?x#%", Integer.MAX_VALUE);

        server.verify(getRequestedFor(urlEqualTo(path)));
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 201})
    void acceptsNewAndExistingPreviewEnvelopesWithoutFollowUpOrDefaultInjection(int status) {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json").withBody("""
                        {"message":"Preview deployment queued.","deployment_uuid":"execution","preview":%s}
                        """.formatted(PREVIEW))));

        var outcome = client().applications().previews().create("app", CreatePreviewRequest.builder(42).build());

        assertThat(outcome.deploymentUuid()).isEqualTo("execution");
        assertThat(outcome.preview().uuid()).isEqualTo("preview-uuid");
        assertThat(outcome.toString()).doesNotContain("execution", "pr.example");
        server.verify(1, postRequestedFor(urlEqualTo(ROOT))
                .withRequestBody(equalToJson("{\"pull_request_id\":42}"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withHeader("Authorization", equalTo("Bearer preview-test-token")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @EnumSource(PreviewGitType.class)
    void sendsGitProviderChoicesAndCanConfigureWithoutDeployment(PreviewGitType provider) {
        stubCreate(201, "Preview created.", "null");
        var builder = CreatePreviewRequest.builder(42).gitType(provider).commit("abcdef0123456789")
                .pullRequestHtmlUrl("https://git.example/pull/42").force(false).instantDeploy(false);
        var configured = builder.build();
        builder.force(true).instantDeploy(true).pullRequestHtmlUrl(null);

        var outcome = client().applications().previews().create("app", configured);

        assertThat(outcome.deploymentUuid()).isNull();
        assertThat(outcome.message()).isEqualTo("Preview created.");
        server.verify(postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson("""
                {"pull_request_id":42,"git_type":"%s","commit":"abcdef0123456789",
                 "pull_request_html_url":"https://git.example/pull/42","force":false,"instant_deploy":false}
                """.formatted(provider.wireValue()))));
        assertThat(configured.force()).isFalse();
        assertThat(configured.instantDeploy()).isFalse();
        assertThat(configured.toString()).doesNotContain("abcdef", "git.example");
    }

    @Test
    void sendsImageTagWithoutForbiddenGitFieldsAndReportsSkippedAsNoQueuedExecution() {
        stubCreate(200, "Deployment skipped by server.", "null");
        var request = CreatePreviewRequest.builder(42).dockerTag("pr_42.v2-rc").force(true).instantDeploy(true)
                .build();

        var outcome = client().applications().previews().create("app", request);

        assertThat(outcome.deploymentUuid()).isNull();
        assertThat(outcome.message()).isEqualTo("Deployment skipped by server.");
        server.verify(postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson("""
                {"pull_request_id":42,"docker_tag":"pr_42.v2-rc","force":true,"instant_deploy":true}
                """)));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(request.toString()).doesNotContain("pr_42");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"https://preview.example:3000,https://other.example:8080"})
    void replacesRegularDomainsIncludingExplicitNullAndEmpty(String domains) {
        server.stubFor(patch(ROOT + "/42").willReturn(okJson("""
                {"uuid":"preview-uuid","pull_request_id":42,"domains":"https://preview.example",
                 "docker_compose_domains":null,"domain_port_overrides":{"https://preview.example":3000}}
                """)));

        var outcome = client().applications().previews().updateDomains("app", 42,
                UpdatePreviewDomainsRequest.domains(domains));

        assertThat(outcome.uuid()).isEqualTo("preview-uuid");
        assertThat(outcome.domains()).isEqualTo("https://preview.example");
        assertThat(outcome.dockerComposeDomains()).isNull();
        assertThat(outcome.domainPortOverrides()).containsEntry("https://preview.example", 3000);
        String expectedDomains = domains == null ? "null" : "\"" + domains + "\"";
        server.verify(patchRequestedFor(urlEqualTo(ROOT + "/42")).withRequestBody(equalToJson(
                "{\"domains\":" + expectedDomains + ",\"force_domain_override\":false}")));
    }

    @Test
    void replacesComposeDomainsWithSnapshotAndPreservesRedirectOmissionVersusNull() {
        server.stubFor(patch(ROOT + "/42").willReturn(okJson("""
                {"uuid":"preview-uuid","pull_request_id":42,"domains":null,
                 "docker_compose_domains":[{"name":"web","domain":null}],"domain_port_overrides":[]}
                """)));
        var web = PreviewComposeDomainRequest.forService("web", "https://web.example:3000");
        var api = PreviewComposeDomainRequest.forService("api", null).withRedirect(null);
        var admin = PreviewComposeDomainRequest.forService("admin", "").withRedirect(ApplicationRedirect.NON_WWW);
        var mutableEntries = new ArrayList<>(List.of(web, api, admin));
        var original = UpdatePreviewDomainsRequest.composeDomains(mutableEntries);
        var request = original.withForceDomainOverride(true);
        mutableEntries.clear();

        var outcome = client().applications().previews().updateDomains("app", 42, request);

        assertThat(original.forceDomainOverride()).isFalse();
        assertThat(request.dockerComposeDomains()).hasSize(3);
        assertThat(web.hasRedirect()).isFalse();
        assertThat(api.hasRedirect()).isTrue();
        assertThat(api.redirect()).isNull();
        assertThat(outcome.domainPortOverrides()).isEmpty();
        assertThat(outcome.dockerComposeDomains().get(0).domain()).isNull();
        assertThat(outcome.dockerComposeDomains().get(0).redirect()).isNull();
        assertThatThrownBy(request.dockerComposeDomains()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(request.toString()).doesNotContain("web.example");
        assertThat(web.toString()).doesNotContain("web.example");
        assertThat(outcome.toString()).doesNotContain("preview-uuid");
        server.verify(patchRequestedFor(urlEqualTo(ROOT + "/42")).withRequestBody(equalToJson("""
                {"docker_compose_domains":[{"name":"web","domain":"https://web.example:3000"},
                 {"name":"api","domain":null,"redirect":null},
                 {"name":"admin","domain":"","redirect":"non-www"}],"force_domain_override":true}
                """)));
    }

    @Test
    void clearsComposeDomainsWithAnEmptyReplacement() {
        server.stubFor(patch(ROOT + "/42").willReturn(okJson("""
                {"uuid":"preview-uuid","pull_request_id":42,"domains":null,
                 "docker_compose_domains":[],"domain_port_overrides":null}
                """)));

        var outcome = client().applications().previews().updateDomains("app", 42,
                UpdatePreviewDomainsRequest.composeDomains(List.of()));

        assertThat(outcome.domains()).isNull();
        assertThat(outcome.domainPortOverrides()).isNull();
        server.verify(patchRequestedFor(urlEqualTo(ROOT + "/42")).withRequestBody(equalToJson("""
                {"docker_compose_domains":[],"force_domain_override":false}
                """)));
    }

    @Test
    void deletesOnlyTheApplicationScopedPreviewWithoutFollowUpPolling() {
        server.stubFor(delete(ROOT + "/42").willReturn(okJson("""
                {"message":"Preview deletion request queued."}
                """)));

        var outcome = client().applications().previews().delete("app", 42);

        assertThat(outcome.message()).isEqualTo("Preview deletion request queued.");
        assertThat(outcome.toString()).doesNotContain("queued");
        server.verify(1, deleteRequestedFor(urlEqualTo(ROOT + "/42")));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("apiErrors")
    void preservesErrorStatusAndDoesNotRetryOrExposeResponseBodies(String operation, int status) {
        String path = operation.equals("list") || operation.equals("create") ? ROOT : ROOT + "/42";
        server.stubFor(request(method(operation), urlEqualTo(path)).willReturn(aResponse().withStatus(status)
                .withHeader("Retry-After", "60").withHeader("Content-Type", "application/json")
                .withBody("{\"message\":\"remote-secret\",\"conflicts\":[\"private-domain\"]}")));

        assertThatThrownBy(() -> invoke(client().applications().previews(), operation))
                .isInstanceOfSatisfying(CoolifyApiException.class,
                        exception -> assertThat(exception.statusCode()).isEqualTo(status))
                .hasMessageNotContaining("remote-secret")
                .hasMessageNotContaining("private-domain")
                .hasMessageNotContaining("preview-test-token")
                .hasCause(null);

        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    static Stream<Arguments> apiErrors() {
        return Stream.of("list", "get", "create", "update", "delete")
                .flatMap(operation -> Stream.of(400, 401, 403, 404, 409, 422, 429, 500)
                        .map(status -> Arguments.of(operation, status)));
    }

    @ParameterizedTest
    @MethodSource("invalidResponses")
    void rejectsMalformedResponsesWithoutParserCausesOrSecretInput(String operation, String body) {
        String path = operation.equals("list") || operation.equals("create") ? ROOT : ROOT + "/42";
        int status = operation.equals("create") ? 201 : 200;
        server.stubFor(request(method(operation), urlEqualTo(path)).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json").withBody(body)));

        assertThatThrownBy(() -> invoke(client().applications().previews(), operation))
                .isInstanceOf(CoolifySerializationException.class)
                .hasMessageNotContaining("remote-secret")
                .hasMessageNotContaining("preview-test-token")
                .hasCause(null);
    }

    static Stream<Arguments> invalidResponses() {
        Stream<Arguments> roots = Stream.of("list", "get", "create", "update", "delete")
                .flatMap(operation -> Stream.of("null", "42", "\"remote-secret\"", "not-json", "{} {}")
                        .map(body -> Arguments.of(operation, body)));
        Stream<Arguments> shapes = Stream.of(
                Arguments.of("list", "{}"),
                Arguments.of("list", "[null]"),
                Arguments.of("get", "[]"),
                Arguments.of("get", "{\"pull_request_id\":\"remote-secret\"}"),
                Arguments.of("get", "{\"pull_request_id\":1.1}"),
                Arguments.of("get", "{\"status\":42}"),
                Arguments.of("get", "{\"docker_compose_domains\":[null]}"),
                Arguments.of("get", "{\"domain_port_overrides\":[3000]}"),
                Arguments.of("get", "{\"domain_port_overrides\":\"remote-secret\"}"),
                Arguments.of("get", "{\"domain_port_overrides\":{\"https://example\":true}}"),
                Arguments.of("get", "{\"domain_port_overrides\":{\"https://example\":3.5}}"),
                Arguments.of("get", "{\"domain_port_overrides\":{\"https://example\":null}}"),
                Arguments.of("get", "{\"domain_port_overrides\":{\"https://example\":\"remote-secret\"}}"),
                Arguments.of("get", "{\"domain_port_overrides\":{\"https://example\":\"999999999999999\"}}"),
                Arguments.of("create", "{}"),
                Arguments.of("create", "{\"message\":\"remote-secret\",\"preview\":{}}"),
                Arguments.of("create", "{\"message\":\"ok\",\"deployment_uuid\":\"\","
                        + "\"preview\":{\"uuid\":\"preview\",\"pull_request_id\":42}}"),
                Arguments.of("create", "{\"message\":\"ok\",\"preview\":[]}"),
                Arguments.of("update", "{}"),
                Arguments.of("update", "{\"uuid\":\"preview\",\"pull_request_id\":0}"),
                Arguments.of("delete", "{}"),
                Arguments.of("delete", "{\"message\":\" \"}"));
        return Stream.concat(roots, shapes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"text/html", "application/octet-stream", ""})
    void rejectsUnexpectedContentTypes(String contentType) {
        server.stubFor(get(ROOT).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", contentType).withBody("[]")));

        assertThatThrownBy(() -> client().applications().previews().list("app"))
                .isInstanceOf(CoolifySerializationException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a\nb", "a\u00a0b", "a\u0000b"})
    void validatesApplicationScopeBeforeSendingAnyOperation(String uuid) {
        var previews = client().applications().previews();

        assertThatIllegalArgumentException().isThrownBy(() -> previews.list(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> previews.get(uuid, 42));
        assertThatIllegalArgumentException().isThrownBy(() -> previews.create(uuid,
                CreatePreviewRequest.builder(42).build()));
        assertThatIllegalArgumentException().isThrownBy(() -> previews.updateDomains(uuid, 42,
                UpdatePreviewDomainsRequest.domains(null)));
        assertThatIllegalArgumentException().isThrownBy(() -> previews.delete(uuid, 42));
        server.verify(0, anyRequestedFor(urlEqualTo(ROOT)));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void validatesPreviewIdentifierBeforeSendingAnyOperation(int identifier) {
        var previews = client().applications().previews();

        assertThatIllegalArgumentException().isThrownBy(() -> previews.get("app", identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> previews.updateDomains("app", identifier,
                UpdatePreviewDomainsRequest.domains(null)));
        assertThatIllegalArgumentException().isThrownBy(() -> previews.delete("app", identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> CreatePreviewRequest.builder(identifier).build());
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsMissingRequestsInvalidProviderModesAndInvalidComposeEntries() {
        var previews = client().applications().previews();
        assertThatIllegalArgumentException().isThrownBy(() -> previews.create("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> previews.updateDomains("app", 42, null));
        assertThatIllegalArgumentException().isThrownBy(() -> CreatePreviewRequest.builder(42)
                .gitType(PreviewGitType.BITBUCKET).build());
        assertThatIllegalArgumentException().isThrownBy(() -> CreatePreviewRequest.builder(42).commit("short")
                .build());
        assertThatIllegalArgumentException().isThrownBy(() -> CreatePreviewRequest.builder(42).dockerTag("-bad")
                .build());
        assertThatIllegalArgumentException().isThrownBy(() -> CreatePreviewRequest.builder(42)
                .dockerTag("x".repeat(129)).build());
        assertThatIllegalArgumentException().isThrownBy(() -> CreatePreviewRequest.builder(42).dockerTag("pr42")
                .gitType(PreviewGitType.GITHUB).build());
        assertThatIllegalArgumentException().isThrownBy(() -> CreatePreviewRequest.builder(42).dockerTag("pr42")
                .commit("abcdef0").build());
        assertThatIllegalArgumentException().isThrownBy(() -> UpdatePreviewDomainsRequest.composeDomains(null));
        var nullEntry = new ArrayList<PreviewComposeDomainRequest>();
        nullEntry.add(null);
        assertThatIllegalArgumentException().isThrownBy(() -> UpdatePreviewDomainsRequest.composeDomains(nullEntry));
        assertThatIllegalArgumentException().isThrownBy(() -> PreviewComposeDomainRequest.forService(" ", null));
        var web = PreviewComposeDomainRequest.forService("web", null);
        assertThatIllegalArgumentException().isThrownBy(() -> UpdatePreviewDomainsRequest.composeDomains(
                List.of(web, web)));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void preservesTimeoutCauseWithoutRetryingAWrite() {
        server.stubFor(post(ROOT).willReturn(aResponse().withFixedDelay(1500).withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{}")));

        assertThatThrownBy(() -> client(Duration.ofMillis(300)).applications().previews().create("app",
                CreatePreviewRequest.builder(42).build())).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(java.net.http.HttpTimeoutException.class);
    }

    @Test
    void reusesTheResourceAcrossConcurrentCallsWithoutSharedMutableRequestState() throws Exception {
        server.stubFor(get(ROOT + "/42").willReturn(okJson(PREVIEW)));
        var previews = client().applications().previews();
        var executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<String>> calls = Stream.generate(() -> (Callable<String>) () ->
                    previews.get("app", 42).uuid()).limit(12).toList();
            for (var result : executor.invokeAll(calls)) {
                assertThat(result.get()).isEqualTo("preview-uuid");
            }
        } finally {
            executor.shutdownNow();
        }
        server.verify(12, getRequestedFor(urlEqualTo(ROOT + "/42")));
    }

    private void stubCreate(int status, String message, String deploymentUuidJson) {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json").withBody("""
                        {"message":"%s","deployment_uuid":%s,"preview":{"uuid":"preview","pull_request_id":42}}
                        """.formatted(message, deploymentUuidJson))));
    }

    private static String method(String operation) {
        return switch (operation) {
            case "list", "get" -> "GET";
            case "create" -> "POST";
            case "update" -> "PATCH";
            case "delete" -> "DELETE";
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    private static void invoke(ApplicationPreviews previews, String operation) {
        switch (operation) {
            case "list" -> previews.list("app");
            case "get" -> previews.get("app", 42);
            case "create" -> previews.create("app", CreatePreviewRequest.builder(42).build());
            case "update" -> previews.updateDomains("app", 42, UpdatePreviewDomainsRequest.domains(null));
            case "delete" -> previews.delete("app", 42);
            default -> throw new IllegalArgumentException("Unknown test operation.");
        }
    }
}
