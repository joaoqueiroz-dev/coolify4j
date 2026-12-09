package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.application.Application;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationBuildPack;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationConfiguration;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationRedirect;
import dev.joaoqueiroz.coolify4j.resource.application.ApplicationSource;
import dev.joaoqueiroz.coolify4j.resource.application.ComposeDomain;
import dev.joaoqueiroz.coolify4j.resource.application.CreateApplicationRequest;
import dev.joaoqueiroz.coolify4j.resource.application.DeleteApplicationOptions;
import dev.joaoqueiroz.coolify4j.resource.application.HealthCheckType;
import dev.joaoqueiroz.coolify4j.resource.application.HttpBasicAuthAlgorithm;
import dev.joaoqueiroz.coolify4j.resource.application.StartApplicationOptions;
import dev.joaoqueiroz.coolify4j.resource.application.StopApplicationOptions;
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
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.notMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.request;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationsHttpTest {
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
                .apiToken("application-test-token").requestTimeout(timeout), fixture.httpClient());
    }

    private static ApplicationConfiguration config(ApplicationSource source, boolean instant) {
        var b = ApplicationConfiguration.builder().name("Example").instantDeploy(instant);
        switch (source) {
            case PUBLIC_GIT, GITHUB_APP, GITEA_APP, DEPLOY_KEY -> b.gitRepository("owner/repository")
                    .gitBranch("main").buildPack(ApplicationBuildPack.RAILPACK);
            case DOCKERFILE -> b.dockerfile("RlJPTSBhbHBpbmU=");
            case DOCKER_IMAGE -> b.dockerRegistryImageName("example/image");
        }
        if (source == ApplicationSource.GITHUB_APP) {
            b.githubAppUuid("github-source");
        }
        if (source == ApplicationSource.GITEA_APP) {
            b.giteaAppUuid("gitea-source");
        }
        if (source == ApplicationSource.DEPLOY_KEY) {
            b.privateKeyUuid("ssh-key");
        }
        return b.build();
    }

    private static CreateApplicationRequest createRequest(ApplicationSource source, boolean instant) {
        return CreateApplicationRequest.builder(source).projectUuid("project").serverUuid("server")
                .environmentUuid("environment").configuration(config(source, instant)).build();
    }

    @Test
    void readsMetadataAndEncodedTagWithoutExposingNestedSecrets() {
        server.stubFor(get(urlPathEqualTo("/api/v1/applications")).willReturn(okJson("""
                [{"uuid":"app","name":"Example","status":"future-status","build_pack":"future-pack",
                  "environment_id":4,"git_repository":"repo","git_branch":"main","settings":{"secret":"hidden"},
                  "git_https_password":"never-expose","docker_compose_raw":"sensitive"}]
                """)));
        var c = client();
        var list = c.applications().list();
        assertThat(list).containsExactly(new Application(null, "app", "Example", null, null,
                "future-status", "future-pack", "repo", "main", 4L));
        assertThatThrownBy(list::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(list.get(0).toString()).doesNotContain("hidden", "never-expose", "sensitive", "repo");
        assertThat(c.applications()).isSameAs(c.applications());
        c.applications().listByTag("staging & blue/#");
        server.verify(getRequestedFor(urlPathEqualTo("/api/v1/applications"))
                .withQueryParam("tag", equalTo("staging & blue/#"))
                .withHeader("Authorization", equalTo("Bearer application-test-token"))
                .withHeader("Accept", equalTo("application/json")));
        server.stubFor(get("/api/v1/applications/app").willReturn(okJson("{\"uuid\":\"app\"}")));
        assertThat(c.applications().get("app").status()).isNull();
    }

    @ParameterizedTest
    @EnumSource(ApplicationSource.class)
    void createsEveryOriginWithPlacementAndOriginSpecificFields(ApplicationSource source) {
        String path = "/api/v1/applications/" + source.wireValue();
        server.stubFor(post(path).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"new-app\",\"domains\":null}")));
        var response = client().applications().create(createRequest(source, false));
        assertThat(response.uuid()).isEqualTo("new-app");
        server.verify(1, postRequestedFor(urlEqualTo(path)).withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(matchingJsonPath("$.project_uuid", equalTo("project")))
                .withRequestBody(matchingJsonPath("$.server_uuid", equalTo("server")))
                .withRequestBody(matchingJsonPath("$.environment_uuid", equalTo("environment")))
                .withRequestBody(matchingJsonPath("$.instant_deploy", equalTo("false")))
                .withRequestBody(notMatching(".*\"source\".*")));
        switch (source) {
            case GITHUB_APP -> server.verify(postRequestedFor(urlEqualTo(path))
                    .withRequestBody(matchingJsonPath("$.github_app_uuid", equalTo("github-source"))));
            case GITEA_APP -> server.verify(postRequestedFor(urlEqualTo(path))
                    .withRequestBody(matchingJsonPath("$.gitea_app_uuid", equalTo("gitea-source"))));
            case DEPLOY_KEY -> server.verify(postRequestedFor(urlEqualTo(path))
                    .withRequestBody(matchingJsonPath("$.private_key_uuid", equalTo("ssh-key"))));
            case DOCKERFILE -> server.verify(postRequestedFor(urlEqualTo(path))
                    .withRequestBody(matchingJsonPath("$.dockerfile", equalTo("RlJPTSBhbHBpbmU="))));
            case DOCKER_IMAGE -> server.verify(postRequestedFor(urlEqualTo(path))
                    .withRequestBody(matchingJsonPath("$.docker_registry_image_name", equalTo("example/image"))));
            default -> server.verify(postRequestedFor(urlEqualTo(path))
                    .withRequestBody(matchingJsonPath("$.build_pack", equalTo("railpack"))));
        }
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @EnumSource(ApplicationSource.class)
    void preservesMessageOnlyCreationAfterInstantDeploymentIsSkipped(ApplicationSource source) {
        server.stubFor(post("/api/v1/applications/" + source.wireValue())
                .willReturn(okJson("{\"message\":\"Deployment skipped\"}")));
        var response = client().applications().create(createRequest(source, true));
        assertThat(response.uuid()).isNull();
        assertThat(response.message()).isEqualTo("Deployment skipped");
    }

    @Test
    void suppliesEnvironmentNameDestinationAndDefaultsInstantDeploymentToFalse() {
        server.stubFor(post("/api/v1/applications/dockerimage").willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("{\"uuid\":\"created\"}")));
        client().applications().create(CreateApplicationRequest.builder(ApplicationSource.DOCKER_IMAGE)
                .projectUuid("project").serverUuid("server").environmentName("Staging Blue")
                .destinationUuid("destination").configuration(ApplicationConfiguration.builder()
                        .dockerRegistryImageName("example/image").build()).build());
        server.verify(postRequestedFor(urlEqualTo("/api/v1/applications/dockerimage"))
                .withRequestBody(matchingJsonPath("$.environment_name", equalTo("Staging Blue")))
                .withRequestBody(matchingJsonPath("$.destination_uuid", equalTo("destination")))
                .withRequestBody(matchingJsonPath("$.instant_deploy", equalTo("false"))));
    }

    @Test
    void updatesTypedConfigurationWithOmissionExplicitNullAndExactWireValues() {
        server.stubFor(patch("/api/v1/applications/app").willReturn(okJson("{\"uuid\":\"app\"}")));
        var b = ApplicationConfiguration.builder().description(null).isAutoDeployEnabled(false)
                .portsExposes("8080").healthCheckType(HealthCheckType.COMMAND).healthCheckCommand("curl localhost")
                .healthCheckPort(8080).limitsCpus("1.5").limitsMemory("512M")
                .gitHttpsPassword("fake-sensitive-token").redirect(ApplicationRedirect.NON_WWW)
                .httpBasicAuthHashAlgorithm(HttpBasicAuthAlgorithm.ARGON2ID)
                .customNetworkAliases("internal-api").customNginxConfiguration("YmFzZTY0")
                .isGitShallowCloneEnabled(false).maxRestartCount(0);
        var response = client().applications().update("app", b.build());
        assertThat(response.uuid()).isEqualTo("app");
        server.verify(patchRequestedFor(urlEqualTo("/api/v1/applications/app")).withRequestBody(equalToJson("""
                {"description":null,"is_auto_deploy_enabled":false,"ports_exposes":"8080",
                 "health_check_type":"cmd","health_check_command":"curl localhost","health_check_port":8080,
                 "limits_cpus":"1.5","limits_memory":"512M","git_https_password":"fake-sensitive-token",
                 "redirect":"non-www","http_basic_auth_hash_algorithm":"argon2id","custom_network_aliases":"internal-api",
                 "custom_nginx_configuration":"YmFzZTY0","is_git_shallow_clone_enabled":false,"max_restart_count":0}
                """)));
        assertThat(b.toString()).doesNotContain("fake-sensitive-token");
        assertThat(b.build().toString()).doesNotContain("fake-sensitive-token");
        server.stubFor(patch("/api/v1/applications/app").willReturn(okJson("{\"message\":\"skipped\"}")));
        assertThat(client().applications().update("app", ApplicationConfiguration.builder()
                .instantDeploy(true).build()).message()).isEqualTo("skipped");
    }

    @Test
    void snapshotsComposeDomainAndNoindexListsWithoutLosingNestedNulls() {
        var domains = new ArrayList<>(List.of(new ComposeDomain("web", "https://example.test",
                ApplicationRedirect.BOTH)));
        var noindex = new ArrayList<>(List.of("https://example.test"));
        var b = ApplicationConfiguration.builder().dockerComposeDomains(domains).noindexDomains(noindex);
        var snapshot = b.build();
        domains.clear();
        noindex.clear();
        b.description("Later");
        assertThat(snapshot.hasDescription()).isFalse();
        assertThat(snapshot.dockerComposeDomains()).hasSize(1);
        assertThatThrownBy(() -> snapshot.noindexDomains().clear()).isInstanceOf(UnsupportedOperationException.class);
        server.stubFor(patch("/api/v1/applications/app").willReturn(okJson("{\"uuid\":\"app\"}")));
        client().applications().update("app", snapshot);
        server.verify(patchRequestedFor(urlEqualTo("/api/v1/applications/app")).withRequestBody(equalToJson("""
                {"docker_compose_domains":[{"name":"web","domain":"https://example.test","redirect":"both"}],
                 "noindex_domains":["https://example.test"]}
                """)));
        assertThat(new ComposeDomain("web", "https://secret.test", null).toString()).doesNotContain("secret.test");
    }

    @Test
    void sendsAllDeletionChoicesExplicitlyAndDoesNotOrchestrateCleanup() {
        server.stubFor(delete(urlPathEqualTo("/api/v1/applications/app")).willReturn(okJson("{\"message\":\"Queued" +
                "\"}")));
        assertThat(client().applications().delete("app").message()).isEqualTo("Queued");
        server.verify(deleteRequestedFor(urlPathEqualTo("/api/v1/applications/app"))
                .withQueryParam("delete_configurations", equalTo("false")).withQueryParam("delete_volumes", equalTo(
                        "false"))
                .withQueryParam("docker_cleanup", equalTo("false")).withQueryParam("delete_connected_networks",
                        equalTo("false"))
                .withQueryParam("delete_backups", equalTo("false")));
        assertThat(server.getAllServeEvents()).hasSize(1);
        assertThat(server.getAllServeEvents().get(0).getRequest().getBodyAsString()).isNullOrEmpty();
        server.resetRequests();
        client().applications().delete("app", new DeleteApplicationOptions(true, true, true, true, true));
        server.verify(deleteRequestedFor(urlPathEqualTo("/api/v1/applications/app"))
                .withQueryParam("delete_configurations", equalTo("true")).withQueryParam("delete_volumes", equalTo(
                        "true"))
                .withQueryParam("docker_cleanup", equalTo("true")).withQueryParam("delete_connected_networks",
                        equalTo("true"))
                .withQueryParam("delete_backups", equalTo("true")));
    }

    @Test
    void startsStopsAndRestartsWithExplicitOptionsUsingOnlyPost() {
        server.stubFor(post(urlPathMatching("/api/v1/applications/app/(start|restart)"))
                .willReturn(okJson("{\"message\":\"Queued or existing\",\"deployment_uuid\":\"execution\"}")));
        server.stubFor(post(urlPathEqualTo("/api/v1/applications/app/stop"))
                .willReturn(okJson("{\"message\":\"Stopping queued\"}")));
        var c = client();
        assertThat(c.applications().start("app").deploymentUuid()).isEqualTo("execution");
        c.applications().start("app", new StartApplicationOptions(true, true));
        c.applications().restart("app");
        c.applications().stop("app");
        c.applications().stop("app", new StopApplicationOptions(true));
        server.verify(postRequestedFor(urlPathEqualTo("/api/v1/applications/app/start"))
                .withQueryParam("force", equalTo("false")).withQueryParam("instant_deploy", equalTo("false")));
        server.verify(postRequestedFor(urlPathEqualTo("/api/v1/applications/app/start"))
                .withQueryParam("force", equalTo("true")).withQueryParam("instant_deploy", equalTo("true")));
        server.verify(postRequestedFor(urlPathEqualTo("/api/v1/applications/app/stop"))
                .withQueryParam("docker_cleanup", equalTo("false")));
        server.verify(postRequestedFor(urlPathEqualTo("/api/v1/applications/app/stop"))
                .withQueryParam("docker_cleanup", equalTo("true")));
        assertThat(server.getAllServeEvents()).allSatisfy(e -> {
            assertThat(e.getRequest().getMethod().getName()).isEqualTo("POST");
            assertThat(e.getRequest().getBodyAsString()).isNullOrEmpty();
        });
    }

    private static Stream<String> operations() {
        return Stream.concat(Stream.of("list", "get", "update", "delete", "start", "stop", "restart"),
                Stream.of(ApplicationSource.values()).map(s -> "create:" + s.name()));
    }

    private static String method(String op) {
        return switch (op) {
            case "list", "get" -> "GET";
            case "update" -> "PATCH";
            case "delete" -> "DELETE";
            default -> "POST";
        };
    }

    private static String path(String op) {
        if (op.startsWith("create:")) {
            return "/api/v1/applications/" + ApplicationSource.valueOf(op.substring(7)).wireValue();
        }
        return switch (op) {
            case "list" -> "/api/v1/applications";
            case "get", "update", "delete" -> "/api/v1/applications/app";
            default -> "/api/v1/applications/app/" + op;
        };
    }

    private static int status(String op) {
        return op.startsWith("create:") ? 201 : 200;
    }

    private static Object invoke(CoolifyClient c, String op) {
        if (op.startsWith("create:")) {
            return c.applications().create(createRequest(ApplicationSource.valueOf(op.substring(7)), false));
        }
        return switch (op) {
            case "list" -> c.applications().list();
            case "get" -> c.applications().get("app");
            case "update" ->
                    c.applications().update("app", ApplicationConfiguration.builder().description(null).build());
            case "delete" -> c.applications().delete("app");
            case "start" -> c.applications().start("app");
            case "stop" -> c.applications().stop("app");
            default -> c.applications().restart("app");
        };
    }

    static Stream<Arguments> failures() {
        return operations().flatMap(op -> Stream.of(400, 401, 403, 404, 409, 422, 429, 500).map(s -> Arguments.of(op,
                s)));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void preservesHttpFailuresWithoutSensitiveBodiesOrSdkRetry(String op, int status) {
        server.stubFor(request(method(op), urlPathEqualTo(path(op))).willReturn(aResponse().withStatus(status)
                .withBody("fake-sensitive-token")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOfSatisfying(CoolifyApiException.class,
                e -> assertThat(e.statusCode()).isEqualTo(status)).hasNoCause().hasMessageNotContaining("fake" +
                "-sensitive-token");
        server.verify(1, anyRequestedFor(urlPathEqualTo(path(op))));
    }

    @ParameterizedTest
    @MethodSource("operations")
    void rejectsMalformedJsonMissingAcknowledgementsAndRedirects(String op) {
        server.stubFor(request(method(op), urlPathEqualTo(path(op))).willReturn(aResponse().withStatus(status(op))
                .withHeader("Content-Type", "application/json").withBody("{fake-sensitive-token")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifySerializationException.class).hasNoCause()
                .hasMessageNotContaining("fake-sensitive-token");
        String body = op.equals("list") ? "[null]" : op.equals("get") ? "{\"environment_id\":\"secret\"}" : "{}";
        server.stubFor(request(method(op), urlPathEqualTo(path(op))).willReturn(aResponse().withStatus(status(op))
                .withHeader("Content-Type", "application/json").withBody(body)));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifySerializationException.class);
        server.stubFor(request(method(op), urlPathEqualTo(path(op))).willReturn(aResponse().withStatus(307)
                .withHeader("Location", server.baseUrl() + "/capture")));
        assertThatThrownBy(() -> invoke(client(), op)).isInstanceOf(CoolifyApiException.class);
        server.verify(0, anyRequestedFor(urlEqualTo("/capture")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"create:DOCKER_IMAGE", "update", "delete", "start", "stop", "restart"})
    void appliesWriteTimeoutWithoutRepeatingMutation(String op) {
        server.stubFor(get("/api/v1/applications").willReturn(okJson("[]")));
        client().applications().list();
        server.resetRequests();
        var c = client(Duration.ofMillis(500));
        server.stubFor(request(method(op), urlPathEqualTo(path(op))).willReturn(aResponse().withFixedDelay(2000)));
        assertThatThrownBy(() -> invoke(c, op)).isInstanceOf(CoolifyConnectionException.class)
                .hasCauseInstanceOf(HttpTimeoutException.class);
        server.verify(1, anyRequestedFor(urlPathEqualTo(path(op))));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "a b", "a\n"})
    void rejectsInvalidIdentifiersBeforeSending(String uuid) {
        var a = client().applications();
        assertThatIllegalArgumentException().isThrownBy(() -> a.get(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> a.update(uuid, ApplicationConfiguration.builder().name(
                "X").build()));
        assertThatIllegalArgumentException().isThrownBy(() -> a.delete(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> a.start(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> a.stop(uuid));
        assertThatIllegalArgumentException().isThrownBy(() -> a.restart(uuid));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsMissingPlacementSourceFieldsEmptyUpdatesAndNullOptionsLocally() {
        var a = client().applications();
        assertThatIllegalArgumentException().isThrownBy(() -> a.create(null));
        assertThatIllegalArgumentException().isThrownBy(() -> CreateApplicationRequest.builder(null).build());
        for (var source : ApplicationSource.values()) {
            assertThatIllegalArgumentException().isThrownBy(() -> CreateApplicationRequest.builder(source)
                    .projectUuid("p").serverUuid("s").environmentUuid("e")
                    .configuration(ApplicationConfiguration.builder().build()).build());
            assertThatIllegalArgumentException().isThrownBy(() -> CreateApplicationRequest.builder(source)
                    .projectUuid("p").serverUuid("s").configuration(config(source, false)).build());
        }
        assertThatIllegalArgumentException().isThrownBy(() -> a.update("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> a.update("app",
                ApplicationConfiguration.builder().build()));
        for (var c : List.of(ApplicationConfiguration.builder().tags(List.of("tag")).build(),
                ApplicationConfiguration.builder().privateKeyUuid("key").build(),
                ApplicationConfiguration.builder().autogenerateDomain(true).build(),
                ApplicationConfiguration.builder().dockerComposeRaw("raw").build())) {
            assertThatIllegalArgumentException().isThrownBy(() -> a.update("app", c));
        }
        assertThatIllegalArgumentException().isThrownBy(() -> ApplicationConfiguration.builder()
                .githubAppUuid("gh").giteaAppUuid("gitea").build());
        assertThatIllegalArgumentException().isThrownBy(() -> a.delete("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> a.start("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> a.stop("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> a.listByTag(" "));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsIncompatibleCreationStatusAndEncodesIdentifiers() {
        server.stubFor(post("/api/v1/applications/dockerimage").willReturn(okJson("{\"message\":\"Unexpected\"}")));
        assertThatThrownBy(() -> client().applications().create(createRequest(ApplicationSource.DOCKER_IMAGE, false)))
                .isInstanceOf(CoolifyApiException.class);
        server.stubFor(get("/api/v1/applications/a%2Fb%3F%23").willReturn(okJson("{\"uuid\":\"encoded\"}")));
        assertThat(client().applications().get("a/b?#").uuid()).isEqualTo("encoded");
    }
}
