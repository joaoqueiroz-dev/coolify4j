package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.team.Team;
import dev.joaoqueiroz.coolify4j.resource.team.TeamMember;
import dev.joaoqueiroz.coolify4j.resource.team.UpdateTeamRequest;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.request;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamsHttpTest {
    private static final String TOKEN = "42|team-test-secret";
    private static final String TEAM_JSON = """
            {"id":0,"name":"Root Team","description":"Team description","personal_team":false,
             "is_build_server_fallback_enabled":false,"scan_images_on_new_servers":true,
             "members":[{"password":"remote-secret"}],"notification_secret":"remote-secret"}
            """;
    private static final Team TEAM = new Team(0L, "Root Team", "Team description", false, false);
    private static final String MEMBER_JSON = """
            {"id":0,"name":"Root Member","email":"member@example.invalid",
             "pivot":{"role":"owner"},"email_change_code":"remote-secret","password":"remote-secret"}
            """;
    private static final TeamMember MEMBER = new TeamMember(0L, "Root Member", "member@example.invalid");
    private static final List<String> OPERATIONS = List.of("list", "get", "members", "current", "currentMembers",
            "update");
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

    private static String path(String operation) {
        return switch (operation) {
            case "list" -> "/api/v1/teams";
            case "get" -> "/api/v1/teams/0";
            case "members" -> "/api/v1/teams/0/members";
            case "currentMembers" -> "/api/v1/team/members";
            default -> "/api/v1/team";
        };
    }

    private static String method(String operation) {
        return operation.equals("update") ? "PATCH" : "GET";
    }

    private static boolean returnsList(String operation) {
        return operation.equals("list") || operation.equals("members") || operation.equals("currentMembers");
    }

    private Object invoke(CoolifyClient client, String operation) {
        return switch (operation) {
            case "list" -> client.teams().list();
            case "get" -> client.teams().get(0);
            case "members" -> client.teams().members(0);
            case "current" -> client.teams().current();
            case "currentMembers" -> client.teams().currentMembers();
            case "update" -> client.teams().updateCurrent(new UpdateTeamRequest(false));
            default -> throw new IllegalArgumentException("Unknown test operation.");
        };
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "members", "current", "currentMembers", "update"})
    void usesCanonicalPathsAndSharedAuthenticationWithTypedMetadata(String operation) {
        boolean memberOperation = operation.equals("members") || operation.equals("currentMembers");
        String metadata = memberOperation ? MEMBER_JSON : TEAM_JSON;
        String body = returnsList(operation) ? "[" + metadata + "]" : metadata;
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(okJson(body)));
        CoolifyClient client = client();

        Object result = invoke(client, operation);

        Object expectedMetadata = memberOperation ? MEMBER : TEAM;
        assertThat(result).isEqualTo(returnsList(operation) ? List.of(expectedMetadata) : expectedMetadata);
        assertThat(client.teams()).isSameAs(client.teams());
        server.verify(1, anyRequestedFor(urlEqualTo(path(operation)))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
        assertThat(server.getAllServeEvents()).hasSize(1);
        if (operation.equals("update")) {
            server.verify(1, patchRequestedFor(urlEqualTo(path(operation)))
                    .withHeader("Content-Type", equalTo("application/json"))
                    .withRequestBody(equalToJson("{\"is_build_server_fallback_enabled\":false}")));
        } else {
            server.verify(1, getRequestedFor(urlEqualTo(path(operation))).withHeader("Content-Type", absent()));
            assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "members", "currentMembers"})
    void returnsImmutableListsIncludingEmptyLists(String operation) {
        server.stubFor(get(path(operation)).willReturn(okJson("[{}]")));
        List<?> result = (List<?>) invoke(client(), operation);
        assertThat(result).hasSize(1);
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);

        server.stubFor(get(path(operation)).willReturn(okJson("[]")));
        assertThat((List<?>) invoke(client(), operation)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"get", "current"})
    void preservesAbsentAndExplicitNullMetadata(String operation) {
        server.stubFor(get(path(operation)).willReturn(okJson("{}")));
        assertThat(invoke(client(), operation)).isEqualTo(new Team(null, null, null, null, null));
        server.stubFor(get(path(operation)).willReturn(okJson("""
                {"id":null,"name":null,"description":null,"personal_team":null,
                 "is_build_server_fallback_enabled":null}
                """)));
        assertThat(invoke(client(), operation)).isEqualTo(new Team(null, null, null, null, null));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, Long.MAX_VALUE})
    void acceptsNonnegativeLongIdentifiers(long teamId) {
        server.stubFor(get("/api/v1/teams/" + teamId).willReturn(okJson("{\"id\":" + teamId + "}")));
        server.stubFor(get("/api/v1/teams/" + teamId + "/members").willReturn(okJson("[]")));

        assertThat(client().teams().get(teamId).id()).isEqualTo(teamId);
        assertThat(client().teams().members(teamId)).isEmpty();
        assertThat(server.getAllServeEvents()).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, Long.MIN_VALUE})
    void rejectsNegativeIdsBeforeSending(long teamId) {
        assertThatIllegalArgumentException().isThrownBy(() -> client().teams().get(teamId));
        assertThatIllegalArgumentException().isThrownBy(() -> client().teams().members(teamId));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsNullUpdateBeforeSending() {
        assertThatIllegalArgumentException().isThrownBy(() -> client().teams().updateCurrent(null));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void sendsOnlyTheExplicitFallbackFlagAndUsesTheServerResponse(boolean enabled) {
        server.stubFor(patch("/api/v1/team").willReturn(okJson("""
                {"id":42,"name":"Updated","is_build_server_fallback_enabled":true}
                """)));

        Team result = client().teams().updateCurrent(new UpdateTeamRequest(enabled));

        assertThat(result).isEqualTo(new Team(42L, "Updated", null, null, true));
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/team"))
                .withRequestBody(equalToJson("{\"is_build_server_fallback_enabled\":" + enabled + "}")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> failures() {
        return OPERATIONS.stream().flatMap(operation -> IntStream.of(400, 401, 403, 404, 409, 422, 429, 500)
                .mapToObj(status -> Arguments.of(operation, status)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesHttpFailuresWithoutRetriesOrLeakingResponseValues(String operation, int status) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(status).withBody("remote-secret " + TOKEN)));

        assertThatThrownBy(() -> invoke(client(), operation))
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain("remote-secret", TOKEN);
                    assertThat(exception.getCause()).isNull();
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> unexpectedStatuses() {
        return OPERATIONS.stream().flatMap(operation -> IntStream.of(201, 202, 204, 307)
                .mapToObj(status -> Arguments.of(operation, status)));
    }

    @ParameterizedTest
    @MethodSource("unexpectedStatuses")
    void rejectsUnexpectedSuccessAndRedirectStatuses(String operation, int status) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(status).withHeader("Location", server.baseUrl() + "/capture")));

        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    private static Stream<Arguments> invalidBodies() {
        return OPERATIONS.stream().flatMap(operation -> Stream.of("", "null", "true", "42", "\"remote-secret\"",
                "{remote-secret", "{} {}", "[] []").map(body -> Arguments.of(operation, body)));
    }

    @ParameterizedTest
    @MethodSource("invalidBodies")
    void rejectsInvalidJsonRootsAndTrailingContentSafely(String operation, String body) {
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(okJson(body)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("remote-secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "members", "current", "currentMembers", "update"})
    void rejectsAnArrayForAnObjectOrAnObjectForAList(String operation) {
        String body = returnsList(operation) ? "{}" : "[]";
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(okJson(body)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class);
    }

    private static Stream<Arguments> invalidTeamFields() {
        return Stream.of("list", "get", "current", "update").flatMap(operation -> Stream.of(
                        "{\"id\":\"42\"}", "{\"id\":1.5}", "{\"id\":9223372036854775808}", "{\"name\":42}",
                        "{\"description\":false}", "{\"personal_team\":\"false\"}",
                        "{\"is_build_server_fallback_enabled\":\"false\"}", "{\"is_build_server_fallback_enabled\":0}")
                .map(body -> Arguments.of(operation, body)));
    }

    @ParameterizedTest
    @MethodSource("invalidTeamFields")
    void rejectsCoercedOrOverflowingTeamFields(String operation, String body) {
        String response = returnsList(operation) ? "[" + body + "]" : body;
        server.stubFor(request(method(operation), urlEqualTo(path(operation))).willReturn(okJson(response)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class);
    }

    private static Stream<Arguments> invalidMemberBodies() {
        return Stream.of("members", "currentMembers").flatMap(operation -> Stream.of(
                "[null]", "[42]", "[\"remote-secret\"]", "[{\"id\":\"42\"}]", "[{\"email\":false}]",
                "[{\"name\":42}]").map(body -> Arguments.of(operation, body)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[null]", "[42]", "[true]"})
    void rejectsNonObjectTeamListElements(String body) {
        server.stubFor(get("/api/v1/teams").willReturn(okJson(body)));
        assertThatThrownBy(() -> client().teams().list()).isInstanceOf(CoolifySerializationException.class);
    }

    @ParameterizedTest
    @MethodSource("invalidMemberBodies")
    void rejectsInvalidMemberElementsAndKnownFieldTypes(String operation, String body) {
        server.stubFor(get(path(operation)).willReturn(okJson(body)));
        assertThatThrownBy(() -> invoke(client(), operation)).isInstanceOf(CoolifySerializationException.class)
                .hasNoCause().hasMessageNotContaining("remote-secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"id\":0}", "{\"is_build_server_fallback_enabled\":false}",
            "{\"id\":null,\"is_build_server_fallback_enabled\":false}",
            "{\"id\":0,\"is_build_server_fallback_enabled\":null}",
            "{\"id\":-1,\"is_build_server_fallback_enabled\":false}"})
    void requiresAnExplicitUpdateAcknowledgement(String body) {
        server.stubFor(patch("/api/v1/team").willReturn(okJson(body)));
        assertThatThrownBy(() -> client().teams().updateCurrent(new UpdateTeamRequest(false)))
                .isInstanceOf(CoolifySerializationException.class);
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void timesOutTheUpdateAfterSeparateHttpsPreparationWithoutRetrying() {
        server.stubFor(get("/api/v1/team").willReturn(okJson(TEAM_JSON)));
        client().teams().current();
        CoolifyClient shortDeadlineClient = client(Duration.ofMillis(500));
        server.stubFor(patch("/api/v1/team").willReturn(okJson(TEAM_JSON).withFixedDelay(2000)));

        assertThatThrownBy(() -> shortDeadlineClient.teams().updateCurrent(new UpdateTeamRequest(false)))
                .isInstanceOf(CoolifyConnectionException.class).hasCauseInstanceOf(HttpTimeoutException.class);
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/team")));
    }

    @Test
    void sharesOneResourceSafelyAcrossConcurrentReads() {
        CoolifyClient client = client();
        for (int id = 0; id < 4; id++) {
            server.stubFor(get("/api/v1/teams/" + id).willReturn(okJson("{\"id\":" + id + "}")));
        }
        List<CompletableFuture<Team>> results = IntStream.range(0, 4)
                .mapToObj(id -> CompletableFuture.supplyAsync(() -> client.teams().get(id)))
                .toList();

        assertThat(results.stream().map(CompletableFuture::join).map(Team::id).toList())
                .containsExactly(0L, 1L, 2L, 3L);
        assertThat(server.getAllServeEvents()).hasSize(4);
    }

    @Test
    void redactsAllModelAndRequestTextWhileKeepingExplicitAccessors() {
        assertThat(TEAM.toString()).doesNotContain("Root Team", "Team description");
        assertThat(MEMBER.toString()).doesNotContain("Root Member", "member@example.invalid");
        assertThat(MEMBER.email()).isEqualTo("member@example.invalid");
        assertThat(new UpdateTeamRequest(false).toString()).isEqualTo("UpdateTeamRequest[content=redacted]");
    }
}
