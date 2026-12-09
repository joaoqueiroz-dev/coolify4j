package dev.joaoqueiroz.coolify4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.resource.application.tag.ApplicationTag;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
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
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationTagsHttpTest {
    private static final String ROOT = "/api/v1/applications/app/tags";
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
                .apiToken("tag-test-token").requestTimeout(timeout), fixture.httpClient());
    }

    @Test
    void listsImmutableMetadataWithOptionalTimestampsAndUnknownFields() {
        server.stubFor(get(ROOT).willReturn(okJson("""
                [{"uuid":"tag-1","name":"production","created_at":"2026-12-01T12:00:00Z",
                  "updated_at":null,"future":true},{"uuid":"tag-2","name":"backend"}]
                """)));
        var client = client();
        var tags = client.applications().tags();

        var result = tags.list("app");

        assertThat(tags).isSameAs(client.applications().tags());
        assertThat(result).containsExactly(
                new ApplicationTag("tag-1", "production", "2026-12-01T12:00:00Z", null),
                new ApplicationTag("tag-2", "backend", null, null));
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(result.toString()).doesNotContain("production", "backend", "tag-1");
        server.verify(getRequestedFor(urlEqualTo(ROOT))
                .withHeader("Authorization", equalTo("Bearer tag-test-token"))
                .withHeader("Accept", equalTo("application/json")));
    }

    @Test
    void acceptsAnApplicationWithoutAssignedTags() {
        server.stubFor(get(ROOT).willReturn(okJson("[]")));

        assertThat(client().applications().tags().list("app")).isEmpty();
    }

    @Test
    void assignsOneNameUnchangedAndReturnsAllAssignmentsWithoutFollowUpRead() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("""
                        [{"uuid":"existing","name":"backend"},{"uuid":"assigned","name":"production"}]
                        """)));

        var result = client().applications().tags().assign("app", " <b>Production</b> ");

        assertThat(result).extracting(ApplicationTag::name).containsExactly("backend", "production");
        server.verify(1, postRequestedFor(urlEqualTo(ROOT))
                .withRequestBody(equalToJson("{\"tag_name\":\" <b>Production</b> \"}"))
                .withHeader("Content-Type", equalTo("application/json")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void assignsMultipleNamesInOneRequestPreservingOrderDuplicatesAndServerOutcome() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201)
                .withHeader("Content-Type", "application/json").withBody("""
                        [{"uuid":"shared","name":"production"},{"uuid":"new","name":"backend"}]
                        """)));
        var names = new ArrayList<>(List.of("Production", " production ", "backend", "Production"));

        var result = client().applications().tags().assignAll("app", names);
        names.clear();

        assertThat(result).extracting(ApplicationTag::uuid).containsExactly("shared", "new");
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        server.verify(1, postRequestedFor(urlEqualTo(ROOT)).withRequestBody(equalToJson("""
                {"tag_names":["Production"," production ","backend","Production"]}
                """)));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void removesOnlyTheAssociationAndReturnsItsAcknowledgement() {
        server.stubFor(delete(ROOT + "/tag").willReturn(okJson("{\"message\":\"Tag removed.\"}")));

        var result = client().applications().tags().remove("app", "tag");

        assertThat(result.message()).isEqualTo("Tag removed.");
        assertThat(result.toString()).doesNotContain("Tag removed.");
        server.verify(1, deleteRequestedFor(urlEqualTo(ROOT + "/tag")));
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void encodesApplicationAndTagIdentifiersAsIndependentPathSegments() {
        String path = "/api/v1/applications/app%2F%3F%23%25/tags/tag%2F%3F%23%25";
        server.stubFor(delete(urlEqualTo(path)).willReturn(okJson("{\"message\":\"Tag removed.\"}")));

        client().applications().tags().remove("app/?#%", "tag/?#%");

        server.verify(deleteRequestedFor(urlEqualTo(path)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ".", "..", "contains space", "line\nfeed", "control\u0001", "no\u00a0space"})
    void rejectsInvalidIdentifiersWithoutSendingRequests(String identifier) {
        var tags = client().applications().tags();

        assertThatIllegalArgumentException().isThrownBy(() -> tags.list(identifier));
        assertThatIllegalArgumentException().isThrownBy(() -> tags.assign(identifier, "production"));
        assertThatIllegalArgumentException().isThrownBy(() -> tags.assignAll(identifier, List.of("production")));
        assertThatIllegalArgumentException().isThrownBy(() -> tags.remove(identifier, "tag"));
        assertThatIllegalArgumentException().isThrownBy(() -> tags.remove("app", identifier));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a", "\ud83d\ude00", "private\nname", "private\u0001name"})
    void rejectsInvalidNamesWithoutLeakingTheirValues(String name) {
        var tags = client().applications().tags();

        assertThatIllegalArgumentException().isThrownBy(() -> tags.assign("app", name))
                .withMessageNotContaining("private");
        assertThatIllegalArgumentException().isThrownBy(() -> tags.assignAll("app", Arrays.asList("valid", name)))
                .withMessageNotContaining("private");
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @Test
    void rejectsNullOrEmptyBatchesWithoutSendingRequests() {
        var tags = client().applications().tags();

        assertThatIllegalArgumentException().isThrownBy(() -> tags.assignAll("app", null));
        assertThatIllegalArgumentException().isThrownBy(() -> tags.assignAll("app", List.of()));
        assertThat(server.getAllServeEvents()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "{}", "[null]", "[{}]", "[{\"uuid\":\"tag\",\"name\":42}]",
            "[{\"uuid\":\"tag\",\"name\":\"secret-name\",\"created_at\":false}]", "[] {}", "not-json"})
    void rejectsMalformedListAndAssignmentResponsesSafely(String body) {
        server.stubFor(get(ROOT).willReturn(okJson(body)));
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201).withBody(body)));
        var tags = client().applications().tags();

        assertThatThrownBy(() -> tags.list("app")).isInstanceOf(CoolifySerializationException.class)
                .hasMessageNotContaining("secret-name").hasNoCause();
        assertThatThrownBy(() -> tags.assign("app", "production"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause();
        assertThat(server.getAllServeEvents()).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{}", "[]", "{\"message\":null}", "{\"message\":\" \"}",
            "{\"message\":true}"})
    void rejectsMissingOrMalformedRemovalAcknowledgements(String body) {
        server.stubFor(delete(ROOT + "/tag").willReturn(okJson(body)));

        assertThatThrownBy(() -> client().applications().tags().remove("app", "tag"))
                .isInstanceOf(CoolifySerializationException.class).hasNoCause();
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 422, 429, 500})
    void preservesHttpErrorsWithoutRetryingOrLeakingBodies(int status) {
        server.stubFor(get(ROOT).willReturn(aResponse().withStatus(status).withBody("private-response")));
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(status).withBody("private-response")));
        server.stubFor(delete(ROOT + "/tag")
                .willReturn(aResponse().withStatus(status).withBody("private-response")));
        var tags = client().applications().tags();

        assertHttpFailure(() -> tags.list("app"), status);
        assertHttpFailure(() -> tags.assign("app", "production"), status);
        assertHttpFailure(() -> tags.assignAll("app", List.of("production")), status);
        assertHttpFailure(() -> tags.remove("app", "tag"), status);
        assertThat(server.getAllServeEvents()).hasSize(4);
    }

    @Test
    void rejectsUnexpectedSuccessStatusesInsteadOfInventingSuccess() {
        server.stubFor(post(ROOT).willReturn(okJson("[]")));
        server.stubFor(delete(ROOT + "/tag").willReturn(aResponse().withStatus(204)));

        assertHttpFailure(() -> client().applications().tags().assign("app", "production"), 200);
        assertHttpFailure(() -> client().applications().tags().remove("app", "tag"), 204);
        assertThat(server.getAllServeEvents()).hasSize(2);
    }

    @Test
    void doesNotFollowRedirectsOrForwardCredentials() {
        server.stubFor(get(ROOT).willReturn(aResponse().withStatus(302).withHeader("Location", "/redirected")));

        assertHttpFailure(() -> client().applications().tags().list("app"), 302);
        assertThat(server.getAllServeEvents()).hasSize(1);
    }

    @Test
    void preservesTimeoutFailureWithoutRetryingAnAssignment() {
        server.stubFor(post(ROOT).willReturn(aResponse().withStatus(201).withFixedDelay(600).withBody("[]")));

        assertThatThrownBy(() -> client(Duration.ofMillis(200)).applications().tags().assign("app", "production"))
                .isInstanceOf(CoolifyConnectionException.class);
        assertThat(server.getAllServeEvents()).hasSizeLessThanOrEqualTo(1);
    }

    private static void assertHttpFailure(Runnable action, int expectedStatus) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(CoolifyApiException.class, exception -> {
            assertThat(exception.statusCode()).isEqualTo(expectedStatus);
            assertThat(exception).hasMessageNotContaining("private-response").hasNoCause();
        });
    }
}
