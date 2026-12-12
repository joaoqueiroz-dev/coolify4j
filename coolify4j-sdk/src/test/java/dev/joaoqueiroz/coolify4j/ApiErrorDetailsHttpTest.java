package dev.joaoqueiroz.coolify4j;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.project.Project;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ApiErrorDetailsHttpTest {
    private static final String PATH = "/api/v1/projects";
    private static LocalHttpsFixture fixture;

    @TempDir
    static Path tlsDirectory;

    @BeforeAll
    static void startServer() throws Exception {
        fixture = LocalHttpsFixture.start(tlsDirectory);
    }

    @AfterAll
    static void stopServer() {
        if (fixture != null) {
            fixture.close();
        }
    }

    @BeforeEach
    void reset() {
        fixture.server().resetAll();
    }

    private ApiTransport transport() {
        return new ApiTransport(fixture.httpClient(), URI.create(fixture.server().baseUrl() + "/api/v1"),
                "local-test-placeholder", Duration.ofSeconds(5));
    }

    private void invoke(String method) {
        ApiTransport transport = transport();
        switch (method) {
            case "GET" -> transport.getObject(Project.class, "projects");
            case "POST" -> transport.postObject(Project.class, Map.of("name", "example"), 201, "projects");
            case "PATCH" -> transport.patchObject(Project.class, Map.of("name", "example"), 201, "projects");
            case "PUT" -> transport.putObject(Project.class, Map.of("name", "example"), "projects");
            case "DELETE" -> transport.deleteObject(Project.class, "projects");
            default -> throw new IllegalArgumentException("Unsupported test method.");
        }
    }

    private void stub(int status, String contentType, String body) {
        var response = aResponse().withStatus(status).withBody(body);
        if (contentType != null) {
            response.withHeader("Content-Type", contentType);
        }
        fixture.server().stubFor(any(urlEqualTo(PATH)).willReturn(response));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST", "PATCH", "PUT", "DELETE"})
    void exposesValidationDetailsForEveryMethodWithoutRepeatingRequests(String method) {
        stub(422, "application/json", """
                {"message":"Validation failed.","errors":{
                  "postgres_db":["Use letters, digits and underscores.","Start with a letter or underscore."],
                  "destination_uuid":"The destination does not belong to the server."
                },"debug":{"ignored":"unknown-content"}}
                """);

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke(method));

        assertThat(error.statusCode()).isEqualTo(422);
        assertThat(error.apiMessage()).isEqualTo("Validation failed.");
        assertThat(error.validationErrors()).containsExactly(
                Map.entry("postgres_db", List.of("Use letters, digits and underscores.",
                        "Start with a letter or underscore.")),
                Map.entry("destination_uuid", List.of("The destination does not belong to the server.")));
        assertThat(error.getMessage()).isEqualTo("Coolify returned HTTP status 422.");
        assertThat(error.getCause()).isNull();
        fixture.server().verify(1, anyRequestedFor(urlEqualTo(PATH)));
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 201, 301, 400, 401, 403, 404, 409, 422, 429, 500, 503})
    void preservesUnexpectedStatusesAndOptionalMessages(int status) {
        stub(status, "application/json", "{\"message\":\"Remote explanation.\"}");
        // GET rejects 201, while POST rejects 200.
        String method = status == 201 ? "GET" : "POST";

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke(method));

        assertThat(error.statusCode()).isEqualTo(status);
        assertThat(error.apiMessage()).isEqualTo("Remote explanation.");
        assertThat(error.validationErrors()).isEmpty();
        assertThat(error.getCause()).isNull();
        fixture.server().verify(1, anyRequestedFor(urlEqualTo(PATH)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "Application/Json; charset=UTF-8", "application/problem+json"})
    void acceptsJsonMediaTypesAndPreservesUnicode(String contentType) {
        stub(422, contentType, "{\"message\":\"Campo inválido.\",\"errors\":{\"name\":[\"Descrição inválida.\"]}}");

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(error.apiMessage()).isEqualTo("Campo inválido.");
        assertThat(error.validationErrors()).containsEntry("name", List.of("Descrição inválida."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "null", "true", "42", "\"text\"", "{} {}",
            "{\"message\":\"unclosed", "{\"message\":42,\"errors\":[\"unsupported\"]}"})
    void keepsHttpFailureWhenErrorBodyCannotBeDecoded(String body) {
        stub(422, "application/json", body);

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(error.statusCode()).isEqualTo(422);
        assertThat(error.apiMessage()).isNull();
        assertThat(error.validationErrors()).isEmpty();
        assertThat(error.getCause()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"text/html", "text/plain", "application/octet-stream"})
    void ignoresNonJsonBodiesEvenWhenTheyContainJson(String contentType) {
        stub(422, contentType, "{\"message\":\"untrusted-content\"}");

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(error.apiMessage()).isNull();
        assertThat(error.validationErrors()).isEmpty();
        assertThat(error.getCause()).isNull();
    }

    @Test
    void ignoresMissingContentTypeAndOversizedBodies() {
        stub(422, null, "{\"message\":\"untrusted-content\"}");
        CoolifyApiException missingType = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(missingType.statusCode()).isEqualTo(422);
        assertThat(missingType.apiMessage()).isNull();

        stub(422, "application/json", "{\"message\":\"" + "x".repeat(64 * 1024) + "\"}");
        CoolifyApiException oversized = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(oversized.statusCode()).isEqualTo(422);
        assertThat(oversized.apiMessage()).isNull();
        assertThat(oversized.validationErrors()).isEmpty();
        assertThat(oversized.getCause()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void appliesTheDiagnosticLimitToResponseBytesAtTheBoundary(int extraBytes) {
        String prefix = "{\"message\":\"É\",\"ignored\":\"";
        String suffix = "\"}";
        int envelopeBytes = (prefix + suffix).getBytes(StandardCharsets.UTF_8).length;
        String body = prefix + "x".repeat(64 * 1024 - envelopeBytes + extraBytes) + suffix;
        assertThat(body.getBytes(StandardCharsets.UTF_8)).hasSize(64 * 1024 + extraBytes);
        stub(422, "application/json", body);

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(error.statusCode()).isEqualTo(422);
        if (extraBytes == 0) {
            assertThat(error.apiMessage()).isEqualTo("É");
        } else {
            assertThat(error.apiMessage()).isNull();
        }
    }

    @Test
    void preservesHttpFailureWhenJsonNestingExceedsTheParserLimit() {
        String body = "{\"message\":\"synthetic-sensitive-marker\",\"ignored\":"
                + "[".repeat(1200) + "0" + "]".repeat(1200) + "}";
        stub(422, "application/json", body);

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(error.statusCode()).isEqualTo(422);
        assertThat(error.apiMessage()).isNull();
        assertThat(error.validationErrors()).isEmpty();
        assertThat(error.getCause()).isNull();
        assertThat(error.toString()).doesNotContain("synthetic-sensitive-marker");
    }

    @Test
    void retainsSupportedFieldsWithoutCoercingUnknownShapes() {
        stub(422, "application/json", """
                {"message":false,"errors":{"valid":["First.","Second."],"single":"One.","empty":[],
                "mixed":["Text.",42],"number":42,"null":null,"nested":{"message":"Not a field message."}}}
                """);

        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        assertThat(error.apiMessage()).isNull();
        assertThat(error.validationErrors()).containsExactly(
                Map.entry("valid", List.of("First.", "Second.")),
                Map.entry("single", List.of("One.")), Map.entry("empty", List.of()));
        assertThatThrownBy(() -> error.validationErrors().put("extra", List.of("No.")))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> error.validationErrors().get("valid").add("No."))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void excludesRemoteTextFromExceptionOutputAndJavaSerialization() throws Exception {
        stub(422, "application/json", """
                {"message":"synthetic-sensitive-marker","errors":{
                  "synthetic-sensitive-marker":["synthetic-sensitive-marker"]},
                  "token":"ignored-body-value"}
                """);
        CoolifyApiException error = catchThrowableOfType(CoolifyApiException.class, () -> invoke("POST"));

        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        assertThat(error.apiMessage()).isEqualTo("synthetic-sensitive-marker");
        assertThat(error.getMessage()).doesNotContain("synthetic-sensitive-marker", "ignored-body-value");
        assertThat(error.getLocalizedMessage()).isEqualTo(error.getMessage());
        assertThat(error.toString()).doesNotContain("synthetic-sensitive-marker", "ignored-body-value");
        assertThat(trace.toString()).doesNotContain("synthetic-sensitive-marker", "ignored-body-value");
        assertThat(error.getCause()).isNull();
        assertThat(error.getSuppressed()).isEmpty();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(error);
        }
        assertThat(bytes.toString(StandardCharsets.ISO_8859_1))
                .doesNotContain("synthetic-sensitive-marker", "ignored-body-value");
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            CoolifyApiException restored = (CoolifyApiException) input.readObject();
            assertThat(restored.statusCode()).isEqualTo(422);
            assertThat(restored.getMessage()).isEqualTo(error.getMessage());
            assertThat(restored.apiMessage()).isNull();
            assertThat(restored.validationErrors()).isEmpty();
        }
    }

    @Test
    void preservesLegacyConstructorAndCopiesSuppliedDiagnostics() {
        CoolifyApiException legacy = new CoolifyApiException(422);
        assertThat(legacy.statusCode()).isEqualTo(422);
        assertThat(legacy.apiMessage()).isNull();
        assertThat(legacy.validationErrors()).isEmpty();

        List<String> messages = new ArrayList<>(List.of("Original."));
        Map<String, List<String>> errors = new LinkedHashMap<>();
        errors.put("name", messages);
        CoolifyApiException error = new CoolifyApiException(422, "Validation failed.", errors);

        messages.add("Later.");
        errors.put("extra", List.of("Later."));

        assertThat(error.validationErrors()).containsExactly(Map.entry("name", List.of("Original.")));
    }
}
