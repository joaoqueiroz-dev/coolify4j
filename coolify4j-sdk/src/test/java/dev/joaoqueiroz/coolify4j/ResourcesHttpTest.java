package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.inventory.Resource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResourcesHttpTest {
    private static final String PATH = "/api/v1/resources";
    private static final String TOKEN = "42|inventory-test-secret";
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
    void loadsMixedResourceMetadataInOneAuthenticatedBodylessRequest() {
        server.stubFor(get(PATH).willReturn(okJson("""
                [{"uuid":"application","name":"App","description":"Example","type":"application",
                  "status":"running:healthy","environment_id":7,"created_at":"2026-12-10T09:30:00Z",
                  "updated_at":"2026-12-10T10:30:00.123456Z"},
                 {"uuid":"service","name":"Automation","type":"service","status":"degraded:unhealthy",
                  "environment_id":7},
                 {"uuid":"database","name":"Catalog","type":"standalone-postgresql","status":"exited:unhealthy",
                  "environment_id":9}]
                """)));
        CoolifyClient client = client();

        List<Resource> result = client.resources().list();

        assertThat(result).containsExactly(
                new Resource("application", "App", "Example", "application", "running:healthy", 7L,
                        "2026-12-10T09:30:00Z", "2026-12-10T10:30:00.123456Z"),
                new Resource("service", "Automation", null, "service", "degraded:unhealthy", 7L, null, null),
                new Resource("database", "Catalog", null, "standalone-postgresql", "exited:unhealthy", 9L, null, null));
        assertThat(client.resources()).isSameAs(client.resources());
        server.verify(1, getRequestedFor(urlEqualTo(PATH))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json"))
                .withHeader("Content-Type", absent()));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    @Test
    void preservesUnknownTypesStatusesAndUnchangedTimestampStrings() {
        server.stubFor(get(PATH).willReturn(okJson("""
                [{"uuid":"future","type":"standalone-future-engine","status":"future:state:excluded",
                  "created_at":"2026-12-10 10:00:00+03:00","updated_at":"future-format"}]
                """)));

        Resource resource = client().resources().list().get(0);

        assertThat(resource.type()).isEqualTo("standalone-future-engine");
        assertThat(resource.status()).isEqualTo("future:state:excluded");
        assertThat(resource.createdAt()).isEqualTo("2026-12-10 10:00:00+03:00");
        assertThat(resource.updatedAt()).isEqualTo("future-format");
        assertThat(resource.environmentId()).isNull();
    }

    @Test
    void keepsMissingAndExplicitNullMetadataNullable() {
        server.stubFor(get(PATH).willReturn(okJson("""
                [{},{"uuid":null,"name":null,"description":null,"type":null,"status":null,
                     "environment_id":null,"created_at":null,"updated_at":null}]
                """)));
        Resource absent = new Resource(null, null, null, null, null, null, null, null);

        assertThat(client().resources().list()).containsExactly(absent, absent);
    }

    @Test
    void returnsImmutableNonemptyAndEmptyResults() {
        server.stubFor(get(PATH).willReturn(okJson("[{\"uuid\":\"resource\"}]")));

        List<Resource> result = client().resources().list();

        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        server.stubFor(get(PATH).willReturn(okJson("[]")));
        List<Resource> empty = client().resources().list();
        assertThat(empty).isEmpty();
        assertThatThrownBy(() -> empty.add(result.get(0))).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void ignoresResourceSpecificAndNestedSecretFieldsAndRedactsRepresentations() {
        server.stubFor(get(PATH).willReturn(okJson("""
                [{"uuid":"resource","name":"private-name","description":"private-description",
                  "docker_compose_raw":"remote-secret","environment_variables":[{"value":"remote-secret"}],
                  "internal_db_url":"postgres://user:remote-secret@localhost/db",
                  "destination":{"server":{"settings":{"token":"remote-secret"}}},
                  "new_field":{"future":"metadata"}}]
                """)));

        List<Resource> result = client().resources().list();

        assertThat(result.get(0).name()).isEqualTo("private-name");
        assertThat(result.get(0).description()).isEqualTo("private-description");
        assertThat(result.get(0).toString()).isEqualTo("Resource[metadata=redacted]");
        assertThat(result.toString()).doesNotContain("remote-secret", "private-name", "private-description", TOKEN);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 429, 500})
    void preservesHttpErrorsWithoutRetainingSecretBodiesOrRetrying(int status) {
        server.stubFor(get(PATH).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json").withHeader("Retry-After", "0")
                .withBody("{\"message\":\"remote-secret\"}")));

        assertThatThrownBy(() -> client().resources().list())
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain("remote-secret", TOKEN);
                    assertThat(exception.getCause()).isNull();
                });
        server.verify(1, getRequestedFor(urlEqualTo(PATH)));
    }

    @ParameterizedTest
    @ValueSource(ints = {201, 202, 204, 302})
    void rejectsUnexpectedSuccessCodesAndDoesNotFollowRedirects(int status) {
        server.stubFor(get(PATH).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withHeader("Location", server.baseUrl() + "/redirected").withBody("[]")));

        assertThatThrownBy(() -> client().resources().list()).isInstanceOf(CoolifyApiException.class);
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{}", "true", "42", "\"remote-secret\"", "{remote-secret", "[] []",
            "[null]", "[42]", "[\"remote-secret\"]"})
    void rejectsInvalidJsonAndEnvelopesWithSafeDiagnostics(String body) {
        server.stubFor(get(PATH).willReturn(okJson(body)));

        assertThatThrownBy(() -> client().resources().list()).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("remote-secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"uuid\":42}", "{\"name\":false}", "{\"description\":{}}", "{\"type\":42}",
            "{\"status\":true}", "{\"environment_id\":\"7\"}", "{\"environment_id\":1.5}",
            "{\"environment_id\":9223372036854775808}", "{\"created_at\":42}", "{\"updated_at\":[]}"})
    void rejectsIncompatibleKnownFieldTypesInsteadOfCoercingThem(String resource) {
        server.stubFor(get(PATH).willReturn(okJson("[" + resource + "]")));

        assertThatThrownBy(() -> client().resources().list()).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause();
    }

    @ParameterizedTest
    @ValueSource(strings = {"text/html", "text/plain"})
    void rejectsNonJsonContentTypes(String contentType) {
        server.stubFor(get(PATH).willReturn(aResponse().withStatus(200).withHeader("Content-Type", contentType)
                .withBody("[]")));

        assertThatThrownBy(() -> client().resources().list()).isInstanceOf(CoolifySerializationException.class);
    }

    @Test
    void appliesTheConfiguredTimeoutWithoutSdkRetriesAfterHttpsPreparation() {
        server.stubFor(get(PATH).willReturn(okJson("[]")));
        client().resources().list();
        server.resetRequests();
        CoolifyClient shortDeadlineClient = client(Duration.ofMillis(500));
        server.stubFor(get(PATH).willReturn(okJson("[]").withFixedDelay(2000)));

        assertThatThrownBy(() -> shortDeadlineClient.resources().list())
                .isInstanceOf(CoolifyConnectionException.class).hasCauseInstanceOf(HttpTimeoutException.class);
        server.verify(1, getRequestedFor(urlEqualTo(PATH)));
    }

    @Test
    void sharesOneInventoryAcrossConcurrentReads() throws Exception {
        server.stubFor(get(PATH).willReturn(okJson("[{\"uuid\":\"resource\",\"type\":\"service\"}]")));
        var resources = client().resources();
        var executor = Executors.newFixedThreadPool(3);
        try {
            var requests = IntStream.range(0, 6).mapToObj(index -> executor.submit(resources::list)).toList();
            for (var request : requests) {
                assertThat(request.get(10, TimeUnit.SECONDS))
                        .containsExactly(new Resource("resource", null, null, "service", null, null, null, null));
            }
            server.verify(6, getRequestedFor(urlEqualTo(PATH)));
        } finally {
            executor.shutdownNow();
        }
    }
}
