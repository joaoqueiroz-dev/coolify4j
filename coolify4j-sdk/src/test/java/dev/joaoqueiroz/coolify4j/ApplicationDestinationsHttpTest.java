package dev.joaoqueiroz.coolify4j;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.application.destination.AddApplicationDestinationRequest;
import dev.joaoqueiroz.coolify4j.resource.application.destination.ApplicationDestination;
import dev.joaoqueiroz.coolify4j.resource.application.destination.ApplicationDestinations;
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
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.request;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationDestinationsHttpTest {
    private static final String ROOT = "/api/v1/applications/app/destinations";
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
        return new CoolifyClient(CoolifyClient.builder().baseUrl(server.baseUrl())
                .apiToken("destination-test-token"), fixture.httpClient());
    }

    @Test
    void listsPrimaryAndAdditionalDestinationsWithImmutableNullableMetadata() {
        server.stubFor(get(ROOT).willReturn(okJson("""
                [{"uuid":"primary","name":"primary-network","network":"coolify","server_uuid":"server-one",
                  "server_id":1,"is_primary":true,"future_field":"ignored"},
                 {"uuid":"additional","name":"other-network","network":null,"server_uuid":null,
                  "server_id":2,"is_primary":false}, {"uuid":"partial"}]
                """)));
        CoolifyClient currentClient = client();
        ApplicationDestinations destinations = currentClient.applications().destinations();
        assertThat(destinations).isSameAs(currentClient.applications().destinations());

        List<ApplicationDestination> result = destinations.list("app");

        assertThat(result).hasSize(3);
        assertThat(result.get(0)).isEqualTo(new ApplicationDestination(
                "primary", "primary-network", "coolify", "server-one", 1L, true));
        assertThat(result.get(1).isPrimary()).isFalse();
        assertThat(result.get(1).network()).isNull();
        assertThat(result.get(1).serverUuid()).isNull();
        assertThat(result.get(2).isPrimary()).isNull();
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(result.toString()).doesNotContain("primary-network", "server-one");
        server.verify(getRequestedFor(urlEqualTo(ROOT))
                .withHeader("Authorization", equalTo("Bearer destination-test-token"))
                .withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void preservesAnEmptyDestinationList() {
        server.stubFor(get(ROOT).willReturn(okJson("[]")));

        assertThat(client().applications().destinations().list("app")).isEmpty();
    }

    @Test
    void attachesOnlyTheExistingUuidWithoutDeployingOrProvisioning() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"message\":\"Destination attached.\",\"uuid\":\"dest/ç?%\",\"future\":true}")));
        AddApplicationDestinationRequest request = new AddApplicationDestinationRequest("dest/ç?%");

        var response = client().applications().destinations().add("app", request);

        assertThat(response.uuid()).isEqualTo("dest/ç?%");
        assertThat(response.message()).isEqualTo("Destination attached.");
        assertThat(response.toString()).doesNotContain("attached", "dest/ç?%");
        assertThat(request.toString()).doesNotContain("dest/ç?%");
        server.verify(1, postRequestedFor(urlEqualTo(ROOT))
                .withHeader("Authorization", equalTo("Bearer destination-test-token"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("{\"destination_uuid\":\"dest/ç?%\"}")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void detachesOnlyTheAdditionalAssociationWithEncodedIdentifiers() {
        String encodedPath = "/api/v1/applications/app%2Fone%3F%23%25/destinations/dest%2Ftwo%3F%23%25";
        server.stubFor(delete(urlEqualTo(encodedPath))
                .willReturn(okJson("{\"message\":\"Destination detached.\"}")));

        var response = client().applications().destinations().remove("app/one?#%", "dest/two?#%");

        assertThat(response.message()).isEqualTo("Destination detached.");
        assertThat(response.toString()).doesNotContain("detached");
        server.verify(1, deleteRequestedFor(urlEqualTo(encodedPath))
                .withHeader("Authorization", equalTo("Bearer destination-test-token")));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isNullOrEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\tb", "a\nb", "a\u0000b", "a\u00a0b"})
    void rejectsInvalidIdentifiersBeforeSendingRequests(String identifier) {
        ApplicationDestinations destinations = client().applications().destinations();
        AddApplicationDestinationRequest request = new AddApplicationDestinationRequest("destination");

        assertThatIllegalArgumentException().isThrownBy(() -> destinations.list(identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> destinations.add(identifier, request));
        assertThatIllegalArgumentException().isThrownBy(() -> destinations.remove(identifier, "destination"));
        assertThatIllegalArgumentException().isThrownBy(() -> destinations.remove("app", identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> new AddApplicationDestinationRequest(identifier));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsNullAttachmentRequestsBeforeSending() {
        assertThatIllegalArgumentException().isThrownBy(() -> client().applications().destinations().add("app", null));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    static Stream<Arguments> rejectedResponses() {
        return Stream.of("GET", "POST", "DELETE").flatMap(method ->
                IntStream.of(202, 204, 301, 400, 401, 403, 404, 422, 429, 500)
                        .mapToObj(status -> Arguments.of(method, status)));
    }

    @ParameterizedTest
    @MethodSource("rejectedResponses")
    void preservesHttpStatusWithoutRetryingOrExposingErrorContent(String method, int status) {
        String path = method.equals("DELETE") ? ROOT + "/destination" : ROOT;
        server.stubFor(request(method, urlEqualTo(path)).willReturn(aResponse().withStatus(status)
                .withHeader("Location", server.baseUrl() + "/must-not-follow")
                .withBody("{\"message\":\"remote-secret\",\"token\":\"destination-test-token\"}")));

        assertThatThrownBy(() -> invoke(method)).isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
            assertThat(exception.statusCode()).isEqualTo(status);
            assertThat(exception).hasMessage("Coolify returned HTTP status " + status + ".");
            assertThat(exception.toString()).doesNotContain("remote-secret", "destination-test-token");
            assertThat(exception.getCause()).isNull();
        });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    static Stream<Arguments> malformedResponses() {
        return Stream.of(
                Arguments.of("GET", "null"),
                Arguments.of("GET", "{}"),
                Arguments.of("GET", "[null]"),
                Arguments.of("GET", "[42]"),
                Arguments.of("GET", "[{\"is_primary\":\"true\"}]"),
                Arguments.of("GET", "[{\"server_id\":1.5}]"),
                Arguments.of("GET", "[{\"name\":42}]"),
                Arguments.of("POST", "{}"),
                Arguments.of("POST", "{\"message\":\"attached\"}"),
                Arguments.of("POST", "{\"message\":\"\",\"uuid\":\"destination\"}"),
                Arguments.of("POST", "{\"message\":\"attached\",\"uuid\":42}"),
                Arguments.of("POST", "[]"),
                Arguments.of("DELETE", "{}"),
                Arguments.of("DELETE", "{\"message\":null}"),
                Arguments.of("DELETE", "{\"message\":\" \"}"),
                Arguments.of("DELETE", "{\"message\":\"remote-secret\"} {}"));
    }

    @ParameterizedTest
    @MethodSource("malformedResponses")
    void rejectsMalformedSuccessfulBodiesWithoutLeakingTheirContents(String method, String body) {
        String path = method.equals("DELETE") ? ROOT + "/destination" : ROOT;
        int status = method.equals("POST") ? 201 : 200;
        server.stubFor(request(method, urlEqualTo(path)).willReturn(aResponse().withStatus(status)
                .withHeader("Content-Type", "application/json").withBody(body)));

        assertThatThrownBy(() -> invoke(method)).isInstanceOfSatisfying(
                CoolifySerializationException.class, exception -> {
                    assertThat(exception.toString()).doesNotContain("remote-secret", body);
                    assertThat(exception.getCause()).isNull();
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void reusesOneResourceAcrossConcurrentCalls() {
        server.stubFor(get(ROOT).willReturn(okJson("[{\"uuid\":\"destination\",\"is_primary\":true}]")));
        ApplicationDestinations destinations = client().applications().destinations();

        List<CompletableFuture<List<ApplicationDestination>>> calls = IntStream.range(0, 8)
                .mapToObj(index -> CompletableFuture.supplyAsync(() -> destinations.list("app"))).toList();

        for (CompletableFuture<List<ApplicationDestination>> call : calls) {
            assertThat(call.join()).extracting(ApplicationDestination::uuid).containsExactly("destination");
        }
        server.verify(8, getRequestedFor(urlEqualTo(ROOT)));
    }

    private void invoke(String method) {
        ApplicationDestinations destinations = client().applications().destinations();
        switch (method) {
            case "GET" -> destinations.list("app");
            case "POST" -> destinations.add("app", new AddApplicationDestinationRequest("destination"));
            case "DELETE" -> destinations.remove("app", "destination");
            default -> throw new IllegalArgumentException("Unexpected test method.");
        }
    }
}
