package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationLogOptions;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseLogOptions;
import dev.joaoqueiroz.coolify4j.resource.log.LogLines;
import dev.joaoqueiroz.coolify4j.resource.log.RuntimeLogs;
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
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuntimeLogsHttpTest {
    private static final String TOKEN = "42|runtime-log-test-secret";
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

    private static String path(String resource) {
        return "/api/v1/" + resource + "/target/logs";
    }

    private static RuntimeLogs invoke(CoolifyClient client, String resource, String uuid) {
        return resource.equals("applications") ? client.applications().logs(uuid) : client.databases().logs(uuid);
    }

    @ParameterizedTest
    @ValueSource(strings = {"applications", "databases"})
    void sendsAuthenticatedBodylessGetWithExplicitBoundedDefaults(String resource) {
        server.stubFor(get(urlPathEqualTo(path(resource)))
                .willReturn(okJson("{\"logs\":\"line 1\\nline 2\\n\",\"future_field\":{\"secret\":\"ignored\"}}")));

        RuntimeLogs result = invoke(client(), resource, "target");

        assertThat(result.logs()).isEqualTo("line 1\nline 2\n");
        assertThat(result.toString()).isEqualTo("RuntimeLogs[content=redacted]");
        server.verify(1, getRequestedFor(urlPathEqualTo(path(resource)))
                .withQueryParam("lines", equalTo("100")).withQueryParam("show_timestamps", equalTo("false"))
                .withQueryParam("service_name", absent())
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")).withHeader("Content-Type", absent()));
        var request = server.getAllServeEvents().get(0).getRequest();
        assertThat(request.getBody()).isEmpty();
        assertThat(request.getQueryParams()).containsOnlyKeys("lines", "show_timestamps");
    }

    @ParameterizedTest
    @ValueSource(strings = {"applications", "databases"})
    void acceptsEmptySnapshotsWithoutInventingMissingLogText(String resource) {
        server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(okJson("{\"logs\":\"\"}")));

        assertThat(invoke(client(), resource, "target").logs()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 10000})
    void preservesExplicitLineBoundsAndTimestamps(int lines) {
        for (String resource : List.of("applications", "databases")) {
            server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(okJson("{\"logs\":\"snapshot\"}")));
        }
        CoolifyClient client = client();

        client.applications().logs("target", new ApplicationLogOptions(LogLines.last(lines), true, null));
        client.databases().logs("target", new DatabaseLogOptions(LogLines.last(lines), true));

        for (String resource : List.of("applications", "databases")) {
            server.verify(1, getRequestedFor(urlPathEqualTo(path(resource)))
                    .withQueryParam("lines", equalTo(Integer.toString(lines)))
                    .withQueryParam("show_timestamps", equalTo("true")));
        }
    }

    @Test
    void usesExplicitAllValueInsteadOfTheLegacyNegativeAlias() {
        for (String resource : List.of("applications", "databases")) {
            server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(okJson("{\"logs\":\"snapshot\"}")));
        }
        CoolifyClient client = client();

        client.applications().logs("target", new ApplicationLogOptions(LogLines.all(), false, null));
        client.databases().logs("target", new DatabaseLogOptions(LogLines.all(), false));

        for (String resource : List.of("applications", "databases")) {
            server.verify(1, getRequestedFor(urlPathEqualTo(path(resource)))
                    .withQueryParam("lines", equalTo("all"))
                    .withQueryParam("show_timestamps", equalTo("false")));
        }
    }

    @Test
    void encodesApplicationServiceSelectorSeparatelyWithoutNormalizationOrQueryInjection() {
        server.stubFor(get(urlPathEqualTo(path("applications"))).willReturn(okJson("{\"logs\":\"snapshot\"}")));
        String serviceName = "backend /?&=+#%ç";

        client().applications().logs("target", new ApplicationLogOptions(LogLines.last(20), true, serviceName));

        server.verify(1, getRequestedFor(urlPathEqualTo(path("applications")))
                .withQueryParam("service_name", equalTo(serviceName)));
        var request = server.getAllServeEvents().get(0).getRequest();
        assertThat(request.getQueryParams()).containsOnlyKeys("lines", "show_timestamps", "service_name");
        assertThat(request.getUrl()).contains("service_name=backend%20%2F%3F%26%3D%2B%23%25%C3%A7");
    }

    @ParameterizedTest
    @ValueSource(strings = {"applications", "databases"})
    void encodesOpaqueIdentifiersAsOnePathSegment(String resource) {
        String encodedPath = "/api/v1/" + resource + "/a%2Fb%3Fc%23d%25%C3%A7/logs";
        server.stubFor(get(urlPathEqualTo(encodedPath)).willReturn(okJson("{\"logs\":\"snapshot\"}")));

        invoke(client(), resource, "a/b?c#d%ç");

        server.verify(1, getRequestedFor(urlPathEqualTo(encodedPath)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\nb", "a\u00a0b", "secret\u0000"})
    void rejectsInvalidIdentifiersBeforeHttp(String uuid) {
        CoolifyClient client = client();

        assertThatIllegalArgumentException().isThrownBy(() -> client.applications().logs(uuid))
                .withMessageNotContaining("secret");
        assertThatIllegalArgumentException().isThrownBy(() -> client.databases().logs(uuid))
                .withMessageNotContaining("secret");
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsMissingOptionsAndLineSelectionsBeforeHttp() {
        CoolifyClient client = client();

        assertThatIllegalArgumentException().isThrownBy(() -> client.applications().logs("target", null));
        assertThatIllegalArgumentException().isThrownBy(() -> client.databases().logs("target", null));
        assertThatIllegalArgumentException().isThrownBy(() -> new ApplicationLogOptions(null, false, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new DatabaseLogOptions(null, false));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -2, 10001, Integer.MAX_VALUE})
    void rejectsOutOfRangeCountsRatherThanRelyingOnServerCoercion(int lines) {
        assertThatIllegalArgumentException().isThrownBy(() -> LogLines.last(lines));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "secret\n", "secret\u0000"})
    void rejectsBlankOrControlSelectorsWithSafeDiagnostics(String serviceName) {
        assertThatIllegalArgumentException().isThrownBy(() ->
                        new ApplicationLogOptions(LogLines.last(100), false, serviceName))
                .withMessageNotContaining("secret");
    }

    private static Stream<Arguments> errors() {
        return Stream.of("applications", "databases").flatMap(resource ->
                IntStream.of(400, 401, 403, 404, 422, 429, 500)
                        .mapToObj(status -> Arguments.of(resource, status)));
    }

    @ParameterizedTest
    @MethodSource("errors")
    void preservesHttpFailuresWithoutHidingErrorsRetryingOrExposingSensitiveBodies(String resource, int status) {
        server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json").withHeader("Retry-After", "0")
                .withBody("{\"message\":\"server-secret\",\"logs\":\"sensitive-logs\"}")));

        assertThatThrownBy(() -> invoke(client(), resource, "target"))
                .isInstanceOfSatisfying(CoolifyApiException.class, error -> {
                    assertThat(error.statusCode()).isEqualTo(status);
                    assertThat(error.toString()).doesNotContain("server-secret", "sensitive-logs", TOKEN);
                    assertThat(error.getCause()).isNull();
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> wrongStatuses() {
        return Stream.of("applications", "databases").flatMap(resource ->
                IntStream.of(201, 202, 204, 301, 302, 307, 308)
                        .mapToObj(status -> Arguments.of(resource, status)));
    }

    @ParameterizedTest
    @MethodSource("wrongStatuses")
    void rejectsUnexpectedSuccessAndDoesNotFollowRedirects(String resource, int status) {
        server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(aResponse().withStatus(status)
                .withHeader("Location", server.baseUrl() + "/redirected")
                .withHeader("Content-Type", "application/json").withBody("{\"logs\":\"snapshot\"}")));

        assertThatThrownBy(() -> invoke(client(), resource, "target")).isInstanceOf(CoolifyApiException.class);
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> invalidBodies() {
        return Stream.of("applications", "databases").flatMap(resource ->
                Stream.of("", "null", "[]", "\"secret\"", "{bad", "{}", "{\"logs\":null}", "{\"logs\":42}",
                                "{\"logs\":true}", "{\"logs\":[]}", "{\"logs\":\"secret\"} {}")
                        .map(body -> Arguments.of(resource, body)));
    }

    @ParameterizedTest
    @MethodSource("invalidBodies")
    void rejectsMalformedBodiesAndMissingOrWrongLogTypesWithoutLeakingParserInput(String resource, String body) {
        server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(okJson(body)));

        assertThatThrownBy(() -> invoke(client(), resource, "target"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause()
                .hasMessageNotContaining("secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"applications", "databases"})
    void rejectsNonJsonSuccessContent(String resource) {
        server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "text/plain").withBody("{\"logs\":\"secret\"}")));

        assertThatThrownBy(() -> invoke(client(), resource, "target"))
                .isInstanceOf(CoolifySerializationException.class).hasMessageNotContaining("secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"applications", "databases"})
    void honorsRequestDeadlinesWithoutExtraSdkAttempts(String resource) {
        String preparationPath = "/api/v1/" + resource + "/target";
        server.stubFor(get(urlEqualTo(preparationPath)).willReturn(okJson("{}")));
        CoolifyClient normalClient = client();
        if (resource.equals("applications")) {
            normalClient.applications().get("target");
        } else {
            normalClient.databases().get("target");
        }
        CoolifyClient shortDeadlineClient = client(Duration.ofMillis(500));
        server.stubFor(get(urlPathEqualTo(path(resource))).willReturn(okJson("{\"logs\":\"snapshot\"}")
                .withFixedDelay(2000)));

        assertThatThrownBy(() -> invoke(shortDeadlineClient, resource, "target"))
                .isInstanceOf(CoolifyConnectionException.class).hasCauseInstanceOf(HttpTimeoutException.class);
        server.verify(1, getRequestedFor(urlPathEqualTo(path(resource))));
        assertThat(server.getAllServeEvents()).hasSize(2);
    }

    @Test
    void keepsOptionDefaultsAndSensitiveRepresentationsExplicit() {
        assertThat(ApplicationLogOptions.defaults().lines().count()).isEqualTo(100);
        assertThat(ApplicationLogOptions.defaults().showTimestamps()).isFalse();
        assertThat(ApplicationLogOptions.defaults().serviceName()).isNull();
        assertThat(DatabaseLogOptions.defaults().lines().count()).isEqualTo(100);
        assertThat(DatabaseLogOptions.defaults().showTimestamps()).isFalse();
        assertThat(LogLines.all().isAll()).isTrue();
        assertThat(LogLines.all().count()).isNull();
        assertThat(LogLines.last(0).isAll()).isFalse();
        assertThat(LogLines.last(10)).isEqualTo(LogLines.last(10));
        assertThat(LogLines.last(10).hashCode()).isEqualTo(LogLines.last(10).hashCode());
        assertThat(LogLines.all()).isNotEqualTo(LogLines.last(0));
        assertThat(new ApplicationLogOptions(LogLines.all(), true, "secret-selector").toString())
                .isEqualTo("ApplicationLogOptions[content=redacted]");
        assertThat(new RuntimeLogs("secret-output").toString()).isEqualTo("RuntimeLogs[content=redacted]");
        assertThatIllegalArgumentException().isThrownBy(() -> new RuntimeLogs(null));
    }
}
