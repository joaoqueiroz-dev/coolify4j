package dev.joaoqueiroz.coolify4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.server.CreateServerRequest;
import dev.joaoqueiroz.coolify4j.resource.server.CreateServerResponse;
import dev.joaoqueiroz.coolify4j.resource.server.DeleteServerOptions;
import dev.joaoqueiroz.coolify4j.resource.server.DeleteServerResponse;
import dev.joaoqueiroz.coolify4j.resource.server.ProxyType;
import dev.joaoqueiroz.coolify4j.resource.server.Server;
import dev.joaoqueiroz.coolify4j.resource.server.ServerRole;
import dev.joaoqueiroz.coolify4j.resource.server.UpdateServerRequest;
import dev.joaoqueiroz.coolify4j.resource.server.UpdateServerResponse;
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
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServersHttpTest {
    private static final String TOKEN = "42|server-local-secret";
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

    private CreateServerRequest minimalCreate() {
        return CreateServerRequest.builder().ip("203.0.113.10").privateKeyUuid("key-id").build();
    }

    @Test
    void listsTypedImmutableMetadataAndIgnoresSensitiveNestedSettings() {
        server.stubFor(get("/api/v1/servers").willReturn(okJson("""
                [{"id":8,"uuid":"srv","name":"Example","description":null,
                  "ip":"203.0.113.10","port":22,"user":"root","future":true,
                  "settings":{"sentinel_token":"remote-secret","server_role":"future-role"}}]
                """)));
        CoolifyClient client = client();
        var results = client.servers().list();
        assertThat(results).containsExactly(new Server(8L, "srv", "Example", null, "203.0.113.10", 22, "root"));
        assertThatThrownBy(results::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(results.get(0).toString()).doesNotContain("remote-secret", "203.0.113.10");
        assertThat(client.servers()).isSameAs(client.servers());
        server.verify(1, getRequestedFor(urlEqualTo("/api/v1/servers"))
                .withHeader("Authorization", equalTo("Bearer " + TOKEN))
                .withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void getsMetadataWithoutRequestingUndocumentedNestedResources() {
        server.stubFor(get("/api/v1/servers/srv").willReturn(okJson(
                "{\"id\":8,\"uuid\":\"srv\",\"port\":2222,\"settings\":{\"future_field\":1}}")));
        assertThat(client().servers().get("srv"))
                .isEqualTo(new Server(8L, "srv", null, null, null, 2222, null));
    }

    @Test
    void sendsMinimalRegistrationWithoutInventingDefaultsOrDeprecatedFlags() {
        server.stubFor(post("/api/v1/servers").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"srv\"}")));
        assertThat(client().servers().create(minimalCreate())).isEqualTo(new CreateServerResponse("srv"));
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/servers"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("{\"ip\":\"203.0.113.10\",\"private_key_uuid\":\"key-id\"}")));
    }

    @Test
    void sendsEveryModernCreateOptionWithCorrectWireNamesAndEnumValues() {
        server.stubFor(post("/api/v1/servers").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"srv\"}")));
        client().servers().create(CreateServerRequest.builder().name("Example").description("Stage")
                .ip("host.example").port(2222).user("deploy").privateKeyUuid("key-id")
                .serverRole(ServerRole.BUILD).instantValidate(false).proxyType(ProxyType.NONE)
                .sshHostKey("ssh-ed25519 test-public-key").build());
        server.verify(1, postRequestedFor(urlEqualTo("/api/v1/servers")).withRequestBody(equalToJson("""
                {"name":"Example","description":"Stage","ip":"host.example","port":2222,"user":"deploy",
                 "private_key_uuid":"key-id","server_role":"build","instant_validate":false,
                 "proxy_type":"none","ssh_host_key":"ssh-ed25519 test-public-key"}
                """)));
    }

    @Test
    void sendsAllModernUpdateFieldsAndReturnsOnlyTheControllerUuid() {
        server.stubFor(patch("/api/v1/servers/srv").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"srv\"}")));
        var update = UpdateServerRequest.builder().name("Updated").description(null)
                .ip("203.0.113.20").port(2222).user("deploy").privateKeyUuid("new-key")
                .serverRole(ServerRole.BOTH).instantValidate(false).proxyType(ProxyType.CADDY)
                .concurrentBuilds(2).dynamicTimeoutSeconds(300).deploymentQueueLimit(10)
                .diskUsageNotificationThreshold(80).diskUsageCheckFrequency("0 * * * *")
                .diskUsageNotificationIntervalHours(24).connectionTimeoutSeconds(15)
                .terminalEnabled(false).wildcardDomain(null).publicIpv4(null).publicIpv6(null)
                .serverTimezone("America/Sao_Paulo").backupCompressionCpuPercentage(50).build();
        assertThat(client().servers().update("srv", update)).isEqualTo(new UpdateServerResponse("srv"));
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/servers/srv")).withRequestBody(equalToJson("""
                {"name":"Updated","description":null,"ip":"203.0.113.20","port":2222,"user":"deploy",
                 "private_key_uuid":"new-key","server_role":"both","instant_validate":false,"proxy_type":"caddy",
                 "concurrent_builds":2,"dynamic_timeout":300,"deployment_queue_limit":10,
                 "server_disk_usage_notification_threshold":80,"server_disk_usage_check_frequency":"0 * * * *",
                 "server_disk_usage_notification_interval_hours":24,"connection_timeout":15,
                 "is_terminal_enabled":false,"wildcard_domain":null,"public_ipv4":null,"public_ipv6":null,
                 "server_timezone":"America/Sao_Paulo","backup_compression_cpu_percentage":50}
                """)));
    }

    @Test
    void omitsUnsetUpdateFieldsWhileRetainingExplicitNullsAndFalse() {
        server.stubFor(patch("/api/v1/servers/srv").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"srv\"}")));
        client().servers().update("srv", UpdateServerRequest.builder().proxyType(null)
                .serverRole(null).instantValidate(false).description(null).build());
        server.verify(1, patchRequestedFor(urlEqualTo("/api/v1/servers/srv")).withRequestBody(equalToJson(
                "{\"proxy_type\":null,\"server_role\":null,\"instant_validate\":false,\"description\":null}")));
    }

    @Test
    void deletionDefaultsExplicitlyDisableAllOptionalDestructiveFlags() {
        server.stubFor(delete(urlPathEqualTo("/api/v1/servers/srv"))
                .willReturn(okJson("{\"message\":\"Server deleted.\"}")));
        assertThat(client().servers().delete("srv")).isEqualTo(new DeleteServerResponse("Server deleted."));
        server.verify(1, deleteRequestedFor(urlPathEqualTo("/api/v1/servers/srv"))
                .withQueryParam("force", equalTo("false"))
                .withQueryParam("delete_from_provider", equalTo("false"))
                .withQueryParam("remove_ssh_key", equalTo("false"))
                .withQueryParam("remove_resources_from_server", equalTo("false"))
                .withHeader("Content-Type", absent()));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(server.getAllServeEvents().get(0).getRequest().getBody()).isEmpty();
    }

    @Test
    void sendsExplicitDeletionChoicesWithoutAddingPreflightOrCleanupCalls() {
        server.stubFor(delete(urlPathEqualTo("/api/v1/servers/srv"))
                .willReturn(okJson("{\"message\":\"Server deleted.\"}")));
        client().servers().delete("srv", DeleteServerOptions.builder().force(true)
                .deleteFromProvider(true).removeSshKey(true).removeResourcesFromServer(true).build());
        server.verify(1, deleteRequestedFor(urlPathEqualTo("/api/v1/servers/srv"))
                .withQueryParam("force", equalTo("true"))
                .withQueryParam("delete_from_provider", equalTo("true"))
                .withQueryParam("remove_ssh_key", equalTo("true"))
                .withQueryParam("remove_resources_from_server", equalTo("true")));
        assertThat(server.getAllServeEvents()).hasSize(1);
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
        return operation.equals("list") || operation.equals("create") ? "/api/v1/servers" : "/api/v1/servers/srv";
    }

    private Object invoke(CoolifyClient client, String operation, String uuid) {
        return switch (operation) {
            case "list" -> client.servers().list();
            case "get" -> client.servers().get(uuid);
            case "create" -> client.servers().create(minimalCreate());
            case "update" -> client.servers().update(uuid, UpdateServerRequest.builder().description(null).build());
            case "delete" -> client.servers().delete(uuid);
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
    void preservesErrorsAndSendsOneSdkAttempt(String operation, int status) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(status).withBody("remote-secret " + TOKEN)));
        assertThatThrownBy(() -> invoke(client(), operation, "srv"))
                .isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
                    assertThat(exception.statusCode()).isEqualTo(status);
                    assertThat(exception.toString()).doesNotContain(TOKEN, "remote-secret");
                });
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "create", "update", "delete"})
    void rejectsUnexpectedStatusAndMalformedJson(String operation) {
        int expected = operation.equals("create") || operation.equals("update") ? 201 : 200;
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation)))
                .willReturn(aResponse().withStatus(expected == 201 ? 200 : 201)));
        assertThatThrownBy(() -> invoke(client(), operation, "srv")).isInstanceOf(CoolifyApiException.class);
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(expected).withHeader("Content-Type", "application/json").withBody("{remote-secret")));
        assertThatThrownBy(() -> invoke(client(), operation, "srv"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause().hasMessageNotContaining("remote" +
                        "-secret");
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "update", "delete"})
    void rejectsIncompleteAcknowledgements(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(operation.equals("delete") ? 200 : 201)
                .withHeader("Content-Type", "application/json").withBody("{}")));
        assertThatThrownBy(() -> invoke(client(), operation, "srv")).isInstanceOf(CoolifySerializationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "get", "create", "update", "delete"})
    void doesNotFollowRedirects(String operation) {
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(307).withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), operation, "srv")).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "update", "delete"})
    void appliesWriteTimeoutWithoutRetry(String operation) {
        server.stubFor(get("/api/v1/servers").willReturn(okJson("[]")));
        client().servers().list();
        CoolifyClient client = client(Duration.ofMillis(500));
        server.stubFor(request(method(operation), urlPathEqualTo(path(operation))).willReturn(aResponse()
                .withStatus(operation.equals("delete") ? 200 : 201).withFixedDelay(2000)));
        assertThatThrownBy(() -> invoke(client, operation, "srv")).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(java.net.http.HttpTimeoutException.class);
        assertThat(server.getAllServeEvents().stream().filter(event ->
                event.getRequest().getMethod().getName().equals(method(operation))).count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"get", "update", "delete"})
    void encodesServerIdentifierAsOnePathSegment(String operation) {
        String encoded = "/api/v1/servers/a%2Fb%3F%23%25%C3%A9";
        server.stubFor(request(method(operation), urlPathEqualTo(encoded)).willReturn(aResponse()
                .withStatus(operation.equals("update") ? 201 : 200)
                .withHeader("Content-Type", "application/json").withBody(
                        operation.equals("delete") ? "{\"message\":\"Deleted\"}" : "{\"uuid\":\"srv\"}")));
        invoke(client(), operation, "a/b?#%é");
        assertThat(server.getAllServeEvents().get(0).getRequest().getUrl()).startsWith(encoded);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n", "a\u00a0b"})
    void rejectsInvalidIdentifiersBeforeRequests(String uuid) {
        for (String operation : new String[]{"get", "update", "delete"}) {
            assertThatIllegalArgumentException().isThrownBy(() -> invoke(client(), operation, uuid));
        }
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsNullRequestAndOptionsLocally() {
        assertThatIllegalArgumentException().isThrownBy(() -> client().servers().create(null));
        assertThatIllegalArgumentException().isThrownBy(() -> client().servers().update("srv", null));
        assertThatIllegalArgumentException().isThrownBy(() -> client().servers().delete("srv", null));
        assertThat(server.getAllServeEvents()).isEmpty();
    }
}
