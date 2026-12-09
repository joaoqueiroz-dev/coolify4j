package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.ApplicationEnvironmentVariable;
import dev.joaoqueiroz.coolify4j.resource.application.environmentvariable.EnvironmentVariableRequest;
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
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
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

class ApplicationEnvironmentVariablesHttpTest {
    private static final String ROOT = "/api/v1/applications/app/envs";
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
    void reset() {
        server.resetAll();
    }

    private CoolifyClient client() {
        return client(Duration.ofSeconds(10));
    }

    private CoolifyClient client(Duration timeout) {
        return new CoolifyClient(CoolifyClient.builder().baseUrl(server.baseUrl())
                .apiToken("variable-test-token").requestTimeout(timeout), fixture.httpClient());
    }

    @Test
    void listsRegularPreviewAndRedactedValuesWithoutInventingDefaults() {
        server.stubFor(get(ROOT).willReturn(okJson("""
                [{"uuid":"regular","key":"API_TOKEN","value":"fake-secret","real_value":"fake-resolved",
                  "is_preview":false,"is_literal":true,"is_runtime":false,"is_buildtime":true,
                  "is_multiline":false,"is_shown_once":false,"is_shared":true,"comment":"Sensitive comment","version":"future"},
                 {"uuid":"preview","key":"API_TOKEN","is_preview":true,"is_shown_once":true,"future":42},{}]
                """)));
        var c = client();
        var vars = c.applications().environmentVariables();
        assertThat(vars).isSameAs(c.applications().environmentVariables());
        var values = vars.list("app");
        assertThat(values.get(0)).isEqualTo(new ApplicationEnvironmentVariable("regular", "API_TOKEN",
                "fake-secret", "fake-resolved", "Sensitive comment", false, true, false, false, false, true, true,
                "future"));
        assertThat(values.get(1).value()).isNull();
        assertThat(values.get(1).realValue()).isNull();
        assertThat(values.get(1).isShownOnce()).isTrue();
        assertThat(values.get(2).isRuntime()).isNull();
        assertThatThrownBy(values::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(values.toString()).doesNotContain("fake-secret", "fake-resolved", "Sensitive comment", "API_TOKEN");
        server.verify(getRequestedFor(urlEqualTo(ROOT)).withHeader("Authorization", equalTo("Bearer variable-test" +
                        "-token"))
                .withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void createsWithExplicitFlagsAndUnchangedMultilineValueWithoutFollowUpRead() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\"}")));
        var request = EnvironmentVariableRequest.builder(" spaced key ").value("line1\nline2=$TOKEN")
                .preview(true).literal(true).multiline(true).shownOnce(true).runtime(false).buildtime(true)
                .comment("Example").build();
        assertThat(client().applications().environmentVariables().create("app", request).uuid()).isEqualTo("created");
        server.verify(1, postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson("""
                {"key":" spaced key ","value":"line1\\nline2=$TOKEN","is_preview":true,
                 "is_literal":true,"is_multiline":true,"is_shown_once":true,"is_runtime":false,
                 "is_buildtime":true,"comment":"Example"}
                """)).withHeader("Content-Type", equalTo("application/json")));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(request.toString()).doesNotContain("line1", "TOKEN", "Example");
    }

    @Test
    void preservesValueOmissionNullAndEmptyAndIndependentBuilderSnapshots() {
        server.stubFor(patch(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"updated\",\"key\":\"KEY\"}")));
        var b = EnvironmentVariableRequest.builder("KEY").runtime(false);
        var omitted = b.build();
        b.value(null).comment(null);
        var explicitNull = b.build();
        b.value("");
        assertThat(omitted.hasValue()).isFalse();
        assertThat(omitted.hasComment()).isFalse();
        assertThat(explicitNull.hasValue()).isTrue();
        assertThat(explicitNull.value()).isNull();
        var api = client().applications().environmentVariables();
        assertThat(api.update("app", omitted).value()).isNull();
        server.verify(patchRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"key\":\"KEY\",\"is_preview\":false,\"is_runtime\":false}")));
        server.resetRequests();
        api.update("app", explicitNull);
        server.verify(patchRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"key\":\"KEY\",\"is_preview\":false,\"is_runtime\":false,\"value\":null,\"comment\":null}")));
        server.resetRequests();
        api.update("app", b.build());
        server.verify(patchRequestedFor(urlEqualTo(ROOT)).withRequestBody(matchingJsonPath("$.value", equalTo(""))));
        assertThat(b.toString()).doesNotContain("KEY");
    }

    @Test
    void selectsPreviewByKeyAndPreservesServerReportedPermanentLock() {
        server.stubFor(patch(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"uuid\":\"preview\",\"key\":\"KEY\",\"is_preview\":true,\"is_shown_once\":true}")));
        var result = client().applications().environmentVariables().update("app",
                EnvironmentVariableRequest.builder("KEY").preview(true).shownOnce(false).value("replacement").build());
        assertThat(result.isShownOnce()).isTrue();
        assertThat(result.value()).isNull();
        server.verify(patchRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson(
                "{\"key\":\"KEY\",\"is_preview\":true,\"is_shown_once\":false,\"value\":\"replacement\"}")));
    }

    @Test
    void createsWithValueOmittedLeavingUpstreamDefaultsIntact() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\"}")));
        client().applications().environmentVariables().create("app", EnvironmentVariableRequest.builder("KEY").build());
        server.verify(postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson("{\"key\":\"KEY\"," +
                "\"is_preview\":false}")));
    }

    @Test
    void bulkUpsertsInOneRequestPreservingOrderDuplicateSelectorsAndPerItemPresence() {
        server.stubFor(patch(ROOT + "/bulk").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("[{\"uuid\":\"normal\",\"key\":\"KEY\"},{\"uuid\":\"preview\",\"is_preview\":true}]")));
        var first = EnvironmentVariableRequest.builder("KEY").value("fake-secret").build();
        var second = EnvironmentVariableRequest.builder("KEY").preview(true).comment(null).build();
        var third = EnvironmentVariableRequest.builder("KEY").value(null).build();
        var result = client().applications().environmentVariables().upsertAll("app", List.of(first, second, third));
        assertThat(result).hasSize(2);
        assertThat(result.get(1).value()).isNull();
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        server.verify(1, patchRequestedFor(urlEqualTo(ROOT + "/bulk")).withRequestBody(equalToJson("""
                {"data":[{"key":"KEY","is_preview":false,"value":"fake-secret"},
                         {"key":"KEY","is_preview":true,"comment":null},
                         {"key":"KEY","is_preview":false,"value":null}]}
                """)));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void deletesOnlyByVariableUuidWithoutPreviewOrFollowUpRequests() {
        server.stubFor(delete(ROOT + "/variable").willReturn(okJson("{\"message\":\"Deleted\"}")));
        assertThat(client().applications().environmentVariables().delete("app", "variable").message()).isEqualTo(
                "Deleted");
        server.verify(1, deleteRequestedFor(urlEqualTo(ROOT + "/variable")));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(server.getAllServeEvents().get(0).getRequest().getBodyAsString()).isNullOrEmpty();
    }

    static Stream<String> operations() {
        return Stream.of("list", "create", "update", "bulk", "delete");
    }

    static String method(String op) {
        return switch (op) {
            case "list" -> "GET";
            case "create" -> "POST";
            case "delete" -> "DELETE";
            default -> "PATCH";
        };
    }

    static String path(String op) {
        return ROOT + (op.equals("bulk") ? "/bulk" : op.equals("delete") ? "/variable" : "");
    }

    static int status(String op) {
        return op.equals("list") || op.equals("delete") ? 200 : 201;
    }

    static Object invoke(CoolifyClient c, String op) {
        var api = c.applications().environmentVariables();
        var item = EnvironmentVariableRequest.builder("KEY").value("fake-secret").build();
        return switch (op) {
            case "list" -> api.list("app");
            case "create" -> api.create("app", item);
            case "update" -> api.update("app", item);
            case "bulk" -> api.upsertAll("app", List.of(item));
            default -> api.delete("app", "variable");
        };
    }

    static Stream<Arguments> failures() {
        return operations().flatMap(op -> Stream.of(400, 401, 403, 404, 409, 422, 429, 500).map(s -> Arguments.of(op,
                s)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesFailuresIncludingPartiallyAppliedBulkWithoutLeakingOrRetrying(String op, int status) {
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(status)
                .withBody("{\"message\":\"fake-secret; earlier items may be saved\"}")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOfSatisfying(CoolifyApiException.class,
                e -> assertThat(e.statusCode()).isEqualTo(status)).hasNoCause().hasMessageNotContaining("fake-secret");
        server.verify(1, anyRequestedFor(urlEqualTo(path(op))));
    }

    @ParameterizedTest
    @MethodSource("operations")
    void rejectsMalformedJsonAndUnexpectedStatusContentTypeAndRedirects(String op) {
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(status(op))
                .withHeader("Content-Type", "application/json").withBody("{fake-secret")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("fake-secret");
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(202)));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifyApiException.class);
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(status(op))
                .withHeader("Content-Type", "text/plain").withBody("fake-secret")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifySerializationException.class);
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(307)
                .withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    static Stream<Arguments> malformed() {
        return Stream.of(Arguments.of("list", "{}"), Arguments.of("list", "[null]"),
                Arguments.of("list", "[{\"is_preview\":\"true\"}]"),
                Arguments.of("update", "{\"value\":42}"), Arguments.of("update", "[]"),
                Arguments.of("update", "{}"), Arguments.of("bulk", "[{}]"), Arguments.of("bulk", "[]"),
                Arguments.of("bulk", "{}"), Arguments.of("bulk", "[null]"),
                Arguments.of("bulk", "[{\"is_runtime\":0}]"),
                Arguments.of("create", "{}"), Arguments.of("create", "{\"uuid\":\" \"}"),
                Arguments.of("delete", "{}"), Arguments.of("delete", "{\"message\":null}"));
    }

    @ParameterizedTest
    @MethodSource("malformed")
    void validatesKnownTypesRootsAndAcknowledgements(String op, String body) {
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withStatus(status(op))
                .withHeader("Content-Type", "application/json").withBody(body)));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifySerializationException.class).hasNoCause();
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "update", "bulk", "delete"})
    void timesOutWritesWithoutExtraSdkAttempts(String op) {
        // Preparation deliberately exceeds the mutation deadline and uses the ordinary client budget.
        server.stubFor(get(ROOT).willReturn(okJson("[]").withFixedDelay(1000)));
        client().applications().environmentVariables().list("app");
        server.resetRequests();
        var c = client(Duration.ofMillis(500));
        server.stubFor(request(method(op), urlEqualTo(path(op))).willReturn(aResponse().withFixedDelay(2000)));
        assertThatThrownBy(() -> invoke(c, op)).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(HttpTimeoutException.class);
        server.verify(1, anyRequestedFor(urlEqualTo(path(op))));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n"})
    void rejectsInvalidIdentifiersBeforeNetwork(String value) {
        var api = client().applications().environmentVariables();
        var item = EnvironmentVariableRequest.builder("KEY").build();
        assertThatIllegalArgumentException().isThrownBy(() -> api.list(value));
        assertThatIllegalArgumentException().isThrownBy(() -> api.create(value, item));
        assertThatIllegalArgumentException().isThrownBy(() -> api.update(value, item));
        assertThatIllegalArgumentException().isThrownBy(() -> api.upsertAll(value, List.of(item)));
        assertThatIllegalArgumentException().isThrownBy(() -> api.delete(value, "var"));
        assertThatIllegalArgumentException().isThrownBy(() -> api.delete("app", value));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsInvalidKeysNullRequestsAndInvalidBatchesLocally() {
        var api = client().applications().environmentVariables();
        for (String key : Arrays.asList(null, "", " ", "KEY\n")) {
            assertThatIllegalArgumentException().isThrownBy(() -> EnvironmentVariableRequest.builder(key).build());
        }
        assertThatIllegalArgumentException().isThrownBy(() -> api.create("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> api.update("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> api.upsertAll("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> api.upsertAll("app", List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> api.upsertAll("app",
                Arrays.asList((EnvironmentVariableRequest) null)));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void encodesBothIdentifiersWithoutChangingOrigin() {
        server.stubFor(get("/api/v1/applications/a%2Fb%3F%23/envs").willReturn(okJson("[]")));
        client().applications().environmentVariables().list("a/b?#");
        server.stubFor(delete("/api/v1/applications/a%2Fb/envs/c%2Fd%3F%23")
                .willReturn(okJson("{\"message\":\"Deleted\"}")));
        client().applications().environmentVariables().delete("a/b", "c/d?#");
        assertThat(server.getAllServeEvents()).hasSize(2);
    }
}
