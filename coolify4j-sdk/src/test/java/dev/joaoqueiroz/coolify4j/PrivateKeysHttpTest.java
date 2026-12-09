package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.privatekey.CreatePrivateKeyRequest;
import dev.joaoqueiroz.coolify4j.resource.privatekey.PrivateKey;
import dev.joaoqueiroz.coolify4j.resource.privatekey.UpdatePrivateKeyRequest;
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

class PrivateKeysHttpTest {
    private static final String MATERIAL = "fake-private-material\nsecond-line";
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
                .apiToken("test-key-token").requestTimeout(timeout), fixture.httpClient());
    }

    @Test
    void readsSensitiveAndRedactedMetadataWithStrictSnakeCaseTypes() {
        server.stubFor(get("/api/v1/security/keys").willReturn(okJson("""
                [{"id":1,"uuid":"key","name":"Example","private_key":"fake-secret",
                  "public_key":"fake-public","fingerprint":"fingerprint","key_type":"future-type",
                  "key_bits":4096,"is_weak":false,"is_git_related":true,"future":42},{}]
                """)));
        CoolifyClient client = client();
        var keys = client.privateKeys().list();
        assertThat(keys.get(0)).isEqualTo(new PrivateKey(1L, "key", "Example", null, "fake-secret",
                "fake-public", "fingerprint", "future-type", 4096, false, true));
        assertThat(keys.get(1).privateKey()).isNull();
        assertThat(keys.get(0).toString()).doesNotContain("fake-secret", "fake-public", "fingerprint");
        assertThatThrownBy(keys::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(client.privateKeys()).isSameAs(client.privateKeys());
        server.verify(getRequestedFor(urlEqualTo("/api/v1/security/keys"))
                .withHeader("Authorization", equalTo("Bearer test-key-token"))
                .withHeader("Accept", equalTo("application/json")));
        server.stubFor(get("/api/v1/security/keys/key").willReturn(okJson("{\"uuid\":\"key\"}")));
        assertThat(client.privateKeys().get("key").privateKey()).isNull();
    }

    @Test
    void createsWithUnchangedMaterialAndOptionalMetadataWithoutFollowUpRead() {
        server.stubFor(post("/api/v1/security/keys").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"new-key\"}")));
        assertThat(client().privateKeys().create(new CreatePrivateKeyRequest(MATERIAL, null, null)).uuid())
                .isEqualTo("new-key");
        server.verify(postRequestedFor(urlEqualTo("/api/v1/security/keys"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("{\"private_key\":\"fake-private-material\\nsecond-line\"}")));
        assertThat(server.getAllServeEvents()).hasSize(1);
        server.resetRequests();
        client().privateKeys().create(new CreatePrivateKeyRequest("ZmFrZQ==", "Example", "Description"));
        server.verify(postRequestedFor(urlEqualTo("/api/v1/security/keys")).withRequestBody(equalToJson(
                "{\"private_key\":\"ZmFrZQ==\",\"name\":\"Example\",\"description\":\"Description\"}")));
    }

    @Test
    void updatesOnlySuppliedFieldsAndPreservesExplicitNullAndBuilderSnapshots() {
        server.stubFor(patch("/api/v1/security/keys/key").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"key\"}")));
        var builder = UpdatePrivateKeyRequest.builder().description(null);
        var snapshot = builder.build();
        builder.name("Renamed").privateKey(MATERIAL);
        assertThat(snapshot.hasName()).isFalse();
        assertThat(snapshot.hasPrivateKey()).isFalse();
        assertThat(client().privateKeys().update("key", snapshot).uuid()).isEqualTo("key");
        server.verify(patchRequestedFor(urlEqualTo("/api/v1/security/keys/key"))
                .withRequestBody(equalToJson("{\"description\":null}")));
        server.resetRequests();
        client().privateKeys().update("key", builder.build());
        server.verify(patchRequestedFor(urlEqualTo("/api/v1/security/keys/key")).withRequestBody(equalToJson(
                "{\"description\":null,\"name\":\"Renamed\",\"private_key\":\"fake-private-material\\nsecond-line\"}")));
        assertThat(builder.toString()).doesNotContain(MATERIAL, "Renamed");
        assertThat(builder.build().toString()).doesNotContain(MATERIAL, "Renamed");
        assertThat(new CreatePrivateKeyRequest(MATERIAL, "Example", null).toString()).doesNotContain(MATERIAL);
    }

    @Test
    void deletesWithNoBodyOrCleanupOrchestration() {
        server.stubFor(delete("/api/v1/security/keys/key").willReturn(okJson("{\"message\":\"Deleted\"}")));
        assertThat(client().privateKeys().delete("key").message()).isEqualTo("Deleted");
        server.verify(1, deleteRequestedFor(urlEqualTo("/api/v1/security/keys/key")));
        assertThat(server.getAllServeEvents().get(0).getRequest().getBodyAsString()).isNullOrEmpty();
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static String method(String op) {
        return switch (op) {
            case "list", "get" -> "GET";
            case "create" -> "POST";
            case "update" -> "PATCH";
            default -> "DELETE";
        };
    }

    private static String path(String op) {
        return "/api/v1/security/keys" + (op.equals("list") || op.equals("create") ? "" : "/key");
    }

    private static Object invoke(CoolifyClient c, String op) {
        return switch (op) {
            case "list" -> c.privateKeys().list();
            case "get" -> c.privateKeys().get("key");
            case "create" -> c.privateKeys().create(new CreatePrivateKeyRequest(MATERIAL, null, null));
            case "update" -> c.privateKeys().update("key", UpdatePrivateKeyRequest.builder().name("New").build());
            default -> c.privateKeys().delete("key");
        };
    }

    static Stream<Arguments> failures() {
        return Stream.of("list", "get", "create", "update", "delete").flatMap(op ->
                Stream.of(400, 401, 403, 404, 422, 429, 500).map(status -> Arguments.of(op, status)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesFailuresWithoutLeakingBodiesOrRetrying(String op, int status) {
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(status)
                .withBody("fake-private-material")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOfSatisfying(CoolifyApiException.class,
                        e -> assertThat(e.statusCode()).isEqualTo(status))
                .hasMessageNotContaining("fake-private-material").hasNoCause();
        server.verify(1, anyRequestedFor(urlEqualTo(path(op))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "create", "update", "delete"})
    void rejectsMalformedJsonAndUnexpectedStatusesAndRedirects(String op) {
        int success = op.equals("create") || op.equals("update") ? 201 : 200;
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(success)
                .withHeader("Content-Type", "application/json").withBody("{fake-private-material")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("fake-private-material");
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(202)));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifyApiException.class);
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(307)
                .withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    static Stream<Arguments> malformed() {
        return Stream.of(Arguments.of("list", "[{\"key_bits\":\"fake-secret\"}]"),
                Arguments.of("get", "{\"is_weak\":\"false\"}"), Arguments.of("get", "[]"),
                Arguments.of("create", "{}"), Arguments.of("update", "{\"uuid\":null}"),
                Arguments.of("delete", "{\"message\":\" \"}"));
    }

    @ParameterizedTest
    @MethodSource("malformed")
    void rejectsIncompatibleKnownTypesAndMissingAcknowledgements(String op, String body) {
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse()
                .withStatus(op.equals("create") || op.equals("update") ? 201 : 200)
                .withHeader("Content-Type", "application/json").withBody(body)));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("fake-secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "update", "delete"})
    void appliesWriteTimeoutWithoutRetry(String op) {
        server.stubFor(get("/api/v1/security/keys").willReturn(okJson("[]")));
        client().privateKeys().list();
        server.resetRequests();
        CoolifyClient c = client(Duration.ofMillis(500));
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withFixedDelay(2000)));
        assertThatThrownBy(() -> invoke(c, op)).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(HttpTimeoutException.class);
        server.verify(1, anyRequestedFor(urlEqualTo(path(op))));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n"})
    void rejectsInvalidIdentifiersAndKeyInputsLocally(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> client().privateKeys().get(value));
        assertThatIllegalArgumentException().isThrownBy(() -> client().privateKeys().delete(value));
        assertThatIllegalArgumentException().isThrownBy(() -> client().privateKeys().update(value,
                UpdatePrivateKeyRequest.builder().name("Example").build()));
        if (value == null || value.isBlank()) {
            assertThatIllegalArgumentException().isThrownBy(() -> new CreatePrivateKeyRequest(value, null, null));
            assertThatIllegalArgumentException().isThrownBy(() -> UpdatePrivateKeyRequest.builder().privateKey(value).build());
            assertThatIllegalArgumentException().isThrownBy(() -> UpdatePrivateKeyRequest.builder().name(value).build());
        }
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsNullRequestsAndEmptyUpdatesLocally() {
        assertThatIllegalArgumentException().isThrownBy(() -> client().privateKeys().create(null));
        assertThatIllegalArgumentException().isThrownBy(() -> client().privateKeys().update("key", null));
        assertThatIllegalArgumentException().isThrownBy(() -> UpdatePrivateKeyRequest.builder().build());
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void encodesOpaqueIdentifiersAsOneSegment() {
        server.stubFor(get("/api/v1/security/keys/a%2Fb%3F%23").willReturn(okJson("{\"uuid\":\"encoded\"}")));
        assertThat(client().privateKeys().get("a/b?#").uuid()).isEqualTo("encoded");
    }
}
