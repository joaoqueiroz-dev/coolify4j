package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;

import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.project.Project;
import dev.joaoqueiroz.coolify4j.resource.project.CreateProjectRequest;
import dev.joaoqueiroz.coolify4j.resource.project.CreateProjectResponse;
import dev.joaoqueiroz.coolify4j.resource.project.UpdateProjectRequest;
import dev.joaoqueiroz.coolify4j.resource.project.UpdateProjectResponse;
import dev.joaoqueiroz.coolify4j.resource.project.DeleteProjectResponse;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.*;

class ProjectsHttpTest {
    private static final String TOKEN = "42|local-test-secret";
    private static WireMockServer server;
    private static HttpClient httpClient;
    @TempDir
    static Path tlsDirectory;

    @BeforeAll
    static void startServer() throws Exception {
        Path keyStorePath = tlsDirectory.resolve("local-test.p12");
        String keytool = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool").toString();
        Process generateCertificate = new ProcessBuilder(keytool, "-genkeypair", "-alias", "local-test",
                "-keyalg", "RSA", "-keysize", "2048", "-validity", "2", "-dname", "CN=localhost",
                "-ext", "SAN=dns:localhost", "-storetype", "PKCS12", "-storepass", "password",
                "-keypass", "password", "-keystore", keyStorePath.toString())
                .redirectErrorStream(true).start();
        generateCertificate.getInputStream().readAllBytes();
        if (generateCertificate.waitFor() != 0) {
            throw new IllegalStateException("Could not generate the local test TLS certificate.");
        }
        server = new WireMockServer(wireMockConfig().dynamicHttpsPort().httpDisabled(true)
                .keystorePath(keyStorePath.toString()).keystoreType("PKCS12")
                .keystorePassword("password").keyManagerPassword("password"));
        server.start();
        // Trust only this locally generated certificate, in this client's context.
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(keyStorePath)) {
            trustStore.load(input, "password".toCharArray());
        }
        TrustManagerFactory trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(trustStore);
        SSLContext tls = SSLContext.getInstance("TLS");
        tls.init(null, trust.getTrustManagers(), null);
        httpClient = HttpClient.newBuilder().sslContext(tls)
                .connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    @AfterAll
    static void stopServer() {
        if (server != null) {
            server.stop();
        }
    }

    @BeforeEach
    void reset() {
        server.resetAll();
    }

    private CoolifyClient client() {
        return new CoolifyClient(builder(), httpClient);
    }

    private CoolifyClient.Builder builder() {
        return CoolifyClient.builder().baseUrl(server.baseUrl()).apiToken(TOKEN);
    }

    @Test
    void createsProjectAndReturnsOnlyItsIdentifier() {
        server.stubFor(post("/api/v1/projects").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\",\"future\":true}")));
        assertThat(client().projects().create(new CreateProjectRequest("Projeto", "Descrição")))
                .isEqualTo(new CreateProjectResponse("created"));
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/projects"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("{\"name\":\"Projeto\",\"description\":\"Descrição\"}")));
    }

    @Test
    void omitsOptionalCreateDescriptionAndEscapesJsonValues() {
        server.stubFor(post("/api/v1/projects").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\"}")));
        client().projects().create(new CreateProjectRequest("Quoted \"name\"", null));
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/projects"))
                .withRequestBody(equalToJson("{\"name\":\"Quoted \\\"name\\\"\"}")));
    }

    @Test
    void updatesOnlySuppliedFieldsAndReturnsTheUpdateAcknowledgement() {
        server.stubFor(patch("/api/v1/projects/project-abc").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"uuid\":\"project-abc\",\"name\":\"Renamed\",\"description\":\"Existing\"}")));
        var response = client().projects().update("project-abc",
                UpdateProjectRequest.builder().name("Renamed").build());
        assertThat(response).isEqualTo(new UpdateProjectResponse("project-abc", "Renamed", "Existing"));
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/projects/project-abc"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("{\"name\":\"Renamed\"}")));
    }

    @Test
    void sendsExplicitNullDescriptionWithoutSendingName() {
        server.stubFor(patch("/api/v1/projects/project-abc").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"uuid\":\"project-abc\",\"name\":\"Existing\",\"description\":null}")));
        assertThat(client().projects().update("project-abc",
                UpdateProjectRequest.builder().description(null).build()).description()).isNull();
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/projects/project-abc"))
                .withRequestBody(equalToJson("{\"description\":null}")));
    }

    @Test
    void sendsBothUpdateFieldsIncludingExplicitNullName() {
        server.stubFor(patch("/api/v1/projects/project-abc").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"uuid\":\"project-abc\",\"name\":\"\",\"description\":\"Updated\"}")));
        client().projects().update("project-abc",
                UpdateProjectRequest.builder().name(null).description("Updated").build());
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/projects/project-abc"))
                .withRequestBody(equalToJson("{\"name\":null,\"description\":\"Updated\"}")));
    }

    @Test
    void deletesWithoutBodyAndReturnsServerAcknowledgement() {
        server.stubFor(delete("/api/v1/projects/project-abc")
                .willReturn(okJson("{\"message\":\"Project deleted.\"}")));
        assertThat(client().projects().delete("project-abc"))
                .isEqualTo(new DeleteProjectResponse("Project deleted."));
        server.verify(1, deleteRequestedFor(urlEqualTo("/api/v1/projects/project-abc"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Content-Type", absent()));
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    private static java.util.stream.Stream<Arguments> writeFailures() {
        return java.util.stream.Stream.of("POST", "PATCH", "DELETE").flatMap(method ->
                java.util.stream.IntStream.of(400, 401, 403, 404, 422, 429, 500)
                        .mapToObj(status -> Arguments.of(method, status)));
    }

    private Object writeOperation(CoolifyClient client, String method, String uuid) {
        return switch (method) {
            case "POST" -> client.projects().create(new CreateProjectRequest("Example", null));
            case "PATCH" -> client.projects().update(uuid,
                    UpdateProjectRequest.builder().name("Updated").build());
            case "DELETE" -> client.projects().delete(uuid);
            default -> throw new IllegalArgumentException("Unknown test method.");
        };
    }

    private String writePath(String method) {
        return method.equals("POST") ? "/api/v1/projects" : "/api/v1/projects/project-abc";
    }

    @ParameterizedTest
    @MethodSource("writeFailures")
    void preservesWriteFailuresWithoutRetriesOrContentLeaks(String method, int status) {
        server.stubFor(request(method, urlEqualTo(writePath(method))).willReturn(aResponse().withStatus(status)
                .withBody("remote-secret " + TOKEN)));
        assertThatThrownBy(() -> writeOperation(client(), method, "project-abc"))
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain(TOKEN, "remote-secret");
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PATCH", "DELETE"})
    void rejectsMissingAcknowledgementFields(String method) {
        server.stubFor(request(method, urlEqualTo(writePath(method))).willReturn(aResponse()
                .withStatus(method.equals("DELETE") ? 200 : 201)
                .withHeader("Content-Type", "application/json").withBody("{}")));
        assertThatThrownBy(() -> writeOperation(client(), method, "project-abc"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause();
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PATCH", "DELETE"})
    void rejectsUnexpectedWriteSuccessStatus(String method) {
        int unexpected = method.equals("DELETE") ? 201 : 200;
        server.stubFor(request(method, urlEqualTo(writePath(method)))
                .willReturn(aResponse().withStatus(unexpected)));
        assertThatThrownBy(() -> writeOperation(client(), method, "project-abc"))
                .isInstanceOfSatisfying(CoolifyApiException.class,
                        exception -> assertThat(exception.statusCode()).isEqualTo(unexpected));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PATCH", "DELETE"})
    void doesNotFollowWriteRedirectsOrForwardCredentials(String method) {
        server.stubFor(request(method, urlEqualTo(writePath(method))).willReturn(aResponse().withStatus(307)
                .withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> writeOperation(client(), method, "project-abc"))
                .isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PATCH", "DELETE"})
    void writeTimeoutDoesNotTriggerSdkRetry(String method) {
        // Warm up TLS so the timeout occurs while the server is handling a write.
        server.stubFor(get("/api/v1/projects").willReturn(okJson("[]")));
        CoolifyClient client = new CoolifyClient(builder().requestTimeout(Duration.ofMillis(500)), httpClient);
        client.projects().list();
        server.stubFor(request(method, urlEqualTo(writePath(method))).willReturn(aResponse()
                .withStatus(method.equals("DELETE") ? 200 : 201).withFixedDelay(2000)));
        assertThatThrownBy(() -> writeOperation(client, method, "project-abc"))
                .isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(java.net.http.HttpTimeoutException.class);
        assertThat(server.getAllServeEvents().stream().filter(event ->
                event.getRequest().getMethod().getName().equals(method)).count()).isEqualTo(1);
    }

    @Test
    void rejectsNullWriteRequestsBeforeSending() {
        assertThatIllegalArgumentException().isThrownBy(() -> client().projects().create(null));
        assertThatIllegalArgumentException().isThrownBy(() -> client().projects().update("abc", null));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n"})
    void validatesUpdateAndDeleteIdentifiersBeforeSending(String identifier) {
        assertThatIllegalArgumentException().isThrownBy(() -> client().projects().update(identifier,
                UpdateProjectRequest.builder().description(null).build()));
        assertThatIllegalArgumentException().isThrownBy(() -> client().projects().delete(identifier));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void getsProjectMetadataAndIgnoresAdditionalEnvironmentFields() {
        server.stubFor(get("/api/v1/projects/project-abc").willReturn(okJson("""
                {"id":9,"uuid":"project-abc","name":"Project","description":null,
                 "environments":[{"uuid":"env-abc","name":"production"}],"future_field":true}
                """)));

        assertThat(client().projects().get("project-abc"))
                .isEqualTo(new Project(9L, "project-abc", "Project", null));
        server.verify(1, getRequestedFor(urlEqualTo("/api/v1/projects/project-abc"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"opaque-id", "part/child", "a?b#c%", "ação"})
    void encodesProjectIdentifiersAsOnePathSegment(String identifier) {
        server.stubFor(get(anyUrl()).willReturn(okJson("{\"id\":1}")));

        assertThat(client().projects().get(identifier).id()).isEqualTo(1L);
        String expected = switch (identifier) {
            case "part/child" -> "part%2Fchild";
            case "a?b#c%" -> "a%3Fb%23c%25";
            case "ação" -> "a%C3%A7%C3%A3o";
            default -> identifier;
        };
        assertThat(server.getAllServeEvents().get(0).getRequest().getUrl())
                .isEqualTo("/api/v1/projects/" + expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", " project", "project ", "a b", "a\r\nb", "a\t", "a\u0000", "a\u00a0b"})
    void rejectsInvalidProjectIdentifiersBeforeRequestExecution(String identifier) {
        assertThatIllegalArgumentException().isThrownBy(() -> client().projects().get(identifier))
                .withMessageStartingWith("Project identifier").withNoCause();
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 429, 500})
    void keepsSingleProjectHttpErrorsExplicitAndSafe(int status) {
        server.stubFor(get("/api/v1/projects/missing").willReturn(aResponse().withStatus(status)
                .withBody("remote-secret " + TOKEN)));
        assertThatThrownBy(() -> client().projects().get("missing"))
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain(TOKEN, "remote-secret");
                    assertThat(exception).hasNoCause();
                });
        server.verify(1, getRequestedFor(urlEqualTo("/api/v1/projects/missing")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{broken", "null", "[]", "[{}]", "42", "true", "{} {}",
            "{\"id\":\"remote-secret\"}", "{\"name\":42}", "{\"id\":1.5}"})
    void rejectsUnexpectedSingleProjectResponses(String body) {
        server.stubFor(get("/api/v1/projects/abc").willReturn(okJson(body)));
        assertThatThrownBy(() -> client().projects().get("abc"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause()
                .hasMessageNotContaining("remote-secret");
    }

    @Test
    void allowsOmittedProjectFieldsWithoutInventingDefaults() {
        server.stubFor(get("/api/v1/projects/abc").willReturn(okJson("{}")));
        assertThat(client().projects().get("abc")).isEqualTo(new Project(null, null, null, null));
    }

    @Test
    void sendsAuthenticatedGetAndReturnsImmutableTypedProjects() {
        server.stubFor(get(urlEqualTo("/api/v1/projects")).willReturn(okJson("""
                [{"id":7,"uuid":"project_abc","name":"Example","description":null,"future_field":{"nested":true}},
                 {"uuid":"second","name":"Another"}]
                """)));
        CoolifyClient client = client();
        List<Project> projects = client.projects().list();

        assertThat(projects).containsExactly(
                new Project(7L, "project_abc", "Example", null),
                new Project(null, "second", "Another", null));
        assertThatThrownBy(() -> projects.clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThat(client.projects()).isSameAs(client.projects());
        server.verify(1, getRequestedFor(urlEqualTo("/api/v1/projects"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    @Test
    void returnsEmptyOnlyForAnEmptyArray() {
        server.stubFor(get("/api/v1/projects").willReturn(okJson("[]")));
        assertThat(client().projects().list()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {201, 204, 400, 401, 403, 404, 422, 429, 500, 503})
    void preservesHttpStatusWithoutRetryingOrExposingRemoteContent(int status) {
        server.stubFor(get("/api/v1/projects").willReturn(aResponse().withStatus(status)
                .withHeader("Retry-After", "60").withBody("secret-remote-body " + TOKEN)));
        assertThatThrownBy(() -> client().projects().list())
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception).hasNoCause();
                    assertThat(exception.toString()).doesNotContain(TOKEN, "secret-remote-body");
                });
        server.verify(1, getRequestedFor(urlEqualTo("/api/v1/projects")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{broken", "null", "{}", "[null]", "[1]", "[\"value\"]",
            "[] {}", "[{\"id\":\"not-a-number-secret\"}]", "[{\"id\":1.2}]", "[{\"name\":7}]", ""})
    void rejectsMalformedAndUnexpectedJsonWithoutLeakingParserContent(String json) {
        server.stubFor(get("/api/v1/projects").willReturn(okJson(json)));
        assertThatThrownBy(() -> client().projects().list())
                .isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("not-a-number-secret");
    }

    @Test
    void rejectsNonJsonSuccessResponses() {
        server.stubFor(get("/api/v1/projects").willReturn(ok("[]").withHeader("Content-Type", "text/html")));
        assertThatThrownBy(() -> client().projects().list()).isInstanceOf(CoolifySerializationException.class);
    }

    @Test
    void doesNotFollowRedirectsToAnotherOrigin() {
        WireMockServer destination = new WireMockServer(wireMockConfig().dynamicPort());
        destination.start();
        try {
            server.stubFor(get("/api/v1/projects").willReturn(aResponse().withStatus(307)
                    .withHeader("Location", destination.baseUrl() + "/capture")));
            assertThatThrownBy(() -> client().projects().list())
                    .isInstanceOfSatisfying(CoolifyApiException.class,
                            exception -> assertThat(exception.statusCode()).isEqualTo(307));
            assertThat(destination.getAllServeEvents()).isEmpty();
        } finally {
            destination.stop();
        }
    }

    @Test
    void enforcesRequestTimeoutAndRetainsTransportCause() {
        server.stubFor(get("/api/v1/projects").willReturn(okJson("[]").withFixedDelay(2000)));
        CoolifyClient client = new CoolifyClient(builder().requestTimeout(Duration.ofMillis(500)), httpClient);
        assertThatThrownBy(() -> client.projects().list()).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(java.net.http.HttpTimeoutException.class);
    }

    @Test
    void restoresInterruptFlag() {
        try {
            Thread.currentThread().interrupt();
            assertThatThrownBy(() -> client().projects().list()).isInstanceOf(CoolifyConnectionException.class)
                    .hasCauseInstanceOf(InterruptedException.class);
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void productionClientDoesNotTrustTheSelfSignedTestCertificate() {
        server.stubFor(get("/api/v1/projects").willReturn(okJson("[]")));
        assertThatThrownBy(() -> builder().build().projects().list())
                .isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(javax.net.ssl.SSLHandshakeException.class);
    }

    @Test
    void translatesConnectionFailures() {
        WireMockServer unavailable = new WireMockServer(wireMockConfig().dynamicHttpsPort().httpDisabled(true));
        unavailable.start();
        String url = unavailable.baseUrl();
        unavailable.stop();
        CoolifyClient client = new CoolifyClient(
                CoolifyClient.builder().baseUrl(url).apiToken(TOKEN), httpClient);
        assertThatThrownBy(() -> client.projects().list()).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(java.io.IOException.class);
    }

    @Test
    void supportsConcurrentCallsOnTheSameClient() throws Exception {
        server.stubFor(get("/api/v1/projects").willReturn(okJson("[{\"id\":1,\"name\":\"Concurrent\"}]")));
        CoolifyClient client = client();
        var pool = Executors.newFixedThreadPool(4);
        try {
            var tasks = java.util.stream.IntStream.range(0, 8)
                    .<java.util.concurrent.Callable<List<Project>>>mapToObj(i -> () -> client.projects().list())
                    .toList();
            for (var result : pool.invokeAll(tasks)) {
                assertThat(result.get()).containsExactly(new Project(1L, null, "Concurrent", null));
            }
            server.verify(8, getRequestedFor(urlEqualTo("/api/v1/projects")));
        } finally {
            pool.shutdownNow();
        }
    }
}
