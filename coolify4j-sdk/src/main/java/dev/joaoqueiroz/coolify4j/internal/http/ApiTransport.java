package dev.joaoqueiroz.coolify4j.internal.http;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.exception.CoolifyApiException;
import dev.joaoqueiroz.coolify4j.exception.CoolifyConnectionException;
import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import dev.joaoqueiroz.coolify4j.internal.serialization.JsonCodec;

/**
 * Shared synchronous HTTP execution; not a supported public SDK contract.
 */
public final class ApiTransport {
    private final HttpClient client;
    private final URI baseUrl;
    private final String token;
    private final Duration requestTimeout;
    private final JsonCodec json = new JsonCodec();

    /**
     * Creates a transport using a shared HTTP client.
     *
     * @param client         HTTP client with redirects disabled
     * @param baseUrl        normalized HTTPS API base
     * @param token          complete API token
     * @param requestTimeout per-request timeout
     */
    public ApiTransport(HttpClient client, URI baseUrl, String token, Duration requestTimeout) {
        if (client.followRedirects() != HttpClient.Redirect.NEVER) {
            throw new IllegalArgumentException("HTTP redirects must be disabled.");
        }
        this.client = client;
        this.baseUrl = baseUrl;
        this.token = token;
        this.requestTimeout = requestTimeout;
    }

    /**
     * Executes a GET returning a typed JSON list. No SDK retries are performed.
     *
     * @param type     model class
     * @param segments separately encoded endpoint path segments
     * @param <T>      model type
     * @return immutable results
     */
    public <T> List<T> getList(Class<T> type, String... segments) {
        return json.readList(execute("GET", 200, null, segments), type);
    }

    /**
     * Reads a list with explicitly encoded query parameters.
     *
     * @param type     model type
     * @param query    query values
     * @param segments path segments
     * @param <T>      result type
     * @return immutable results
     */
    public <T> List<T> getList(Class<T> type, Map<String, String> query, String... segments) {
        return json.readList(execute("GET", 200, null,
                ApiUri.withQuery(ApiUri.append(baseUrl, segments), query)), type);
    }

    /**
     * Decoded internal response retaining the status for endpoint-specific envelopes.
     *
     * @param status HTTP status
     * @param value  decoded object
     * @param <T>    result type
     */
    public record ObjectResponse<T>(int status, T value) {
        @Override
        public String toString() {
            return "ObjectResponse[content=redacted]";
        }
    }

    /**
     * Sends a JSON POST accepting the explicit normal and alternate success statuses.
     *
     * @param type            model type
     * @param body            payload
     * @param expectedStatus  normal status
     * @param alternateStatus documented alternate status
     * @param segments        path segments
     * @param <T>             result type
     * @return decoded object with status
     */
    public <T> ObjectResponse<T> postResponse(Class<T> type, Object body, int expectedStatus,
                                              int alternateStatus, String... segments) {
        HttpResponse<byte[]> response = send("POST", expectedStatus, alternateStatus, json.write(body),
                ApiUri.append(baseUrl, segments));
        return new ObjectResponse<>(response.statusCode(), json.readObject(response.body(), type));
    }

    /**
     * Sends a bodyless POST with encoded query options.
     *
     * @param type     model type
     * @param query    query values
     * @param segments path segments
     * @param <T>      result type
     * @return decoded acknowledgement (200)
     */
    public <T> T postWithQuery(Class<T> type, Map<String, String> query, String... segments) {
        return json.readObject(execute("POST", 200, null,
                ApiUri.withQuery(ApiUri.append(baseUrl, segments), query)), type);
    }

    /**
     * Executes a GET returning one typed JSON object. No SDK retries are performed.
     *
     * @param type     model class
     * @param segments separately encoded endpoint path segments
     * @param <T>      model type
     * @return decoded object
     */
    public <T> T getObject(Class<T> type, String... segments) {
        return json.readObject(execute("GET", 200, null, segments), type);
    }

    /**
     * Executes GET with encoded query parameters and decodes one object.
     *
     * @param type     response model class
     * @param query    unencoded query names and values
     * @param segments endpoint path segments
     * @param <T>      response type
     * @return decoded response
     */
    public <T> T getObject(Class<T> type, Map<String, String> query, String... segments) {
        return json.readObject(execute("GET", 200, null,
                ApiUri.withQuery(ApiUri.append(baseUrl, segments), query)), type);
    }

    /**
     * Sends JSON using POST and decodes the expected 201 object response.
     *
     * @param type     response model class
     * @param body     internal request payload
     * @param segments endpoint path segments
     * @param <T>      response type
     * @return decoded response
     */
    public <T> T postObject(Class<T> type, Object body, String... segments) {
        return postObject(type, body, 201, segments);
    }

    /**
     * Sends POST with the endpoint's expected status; a null body sends no content.
     *
     * @param type           response model class
     * @param body           internal payload, or null for a bodyless POST
     * @param expectedStatus documented success status
     * @param segments       endpoint path segments
     * @param <T>            response type
     * @return decoded response
     */
    public <T> T postObject(Class<T> type, Object body, int expectedStatus, String... segments) {
        return json.readObject(execute("POST", expectedStatus,
                body == null ? null : json.write(body), segments), type);
    }

    /**
     * Sends JSON using POST and decodes the endpoint's array acknowledgement.
     *
     * @param type           element model
     * @param body           internal payload
     * @param expectedStatus documented success status
     * @param segments       path segments
     * @param <T>            element type
     * @return immutable decoded results
     */
    public <T> List<T> postList(Class<T> type, Object body, int expectedStatus, String... segments) {
        return json.readList(execute("POST", expectedStatus, json.write(body), segments), type);
    }

    /**
     * Sends JSON using PATCH and decodes the expected 201 object response.
     *
     * @param type     response model class
     * @param body     internal request payload
     * @param segments endpoint path segments
     * @param <T>      response type
     * @return decoded response
     */
    public <T> T patchObject(Class<T> type, Object body, String... segments) {
        return patchObject(type, body, 201, segments);
    }

    /**
     * Sends JSON using PATCH with the endpoint's explicit expected status.
     *
     * @param type           response model class
     * @param body           internal request payload
     * @param expectedStatus endpoint success status
     * @param segments       endpoint path segments
     * @param <T>            response type
     * @return decoded response
     */
    public <T> T patchObject(Class<T> type, Object body, int expectedStatus, String... segments) {
        return json.readObject(execute("PATCH", expectedStatus, json.write(body), segments), type);
    }

    /**
     * Sends a schedule replacement accepting its documented 200/201 statuses.
     *
     * @param type     response model
     * @param body     internal JSON payload
     * @param segments encoded path segments
     * @param <T>      response type
     * @return decoded acknowledgement
     */
    public <T> T putObject(Class<T> type, Object body, String... segments) {
        HttpResponse<byte[]> response = send("PUT", 200, 201, json.write(body), ApiUri.append(baseUrl, segments));
        return json.readObject(response.body(), type);
    }

    /**
     * Sends JSON using PATCH and decodes an array acknowledgement.
     *
     * @param type           element type
     * @param body           internal payload
     * @param expectedStatus documented endpoint status
     * @param segments       path segments
     * @param <T>            element type
     * @return immutable decoded list
     */
    public <T> List<T> patchList(Class<T> type, Object body, int expectedStatus, String... segments) {
        return json.readList(execute("PATCH", expectedStatus, json.write(body), segments), type);
    }

    /**
     * Sends a bodyless DELETE and decodes the expected 200 object response.
     *
     * @param type     response model class
     * @param segments endpoint path segments
     * @param <T>      response type
     * @return decoded response
     */
    public <T> T deleteObject(Class<T> type, String... segments) {
        return json.readObject(execute("DELETE", 200, null, segments), type);
    }

    /**
     * Sends a bodyless DELETE with encoded query options.
     *
     * @param type     response model class
     * @param query    unencoded query names and values
     * @param segments endpoint path segments
     * @param <T>      response type
     * @return acknowledgement object
     */
    public <T> T deleteObject(Class<T> type, Map<String, String> query, String... segments) {
        return json.readObject(execute("DELETE", 200, null,
                ApiUri.withQuery(ApiUri.append(baseUrl, segments), query)), type);
    }

    private byte[] execute(String method, int expectedStatus, byte[] body, String... segments) {
        return execute(method, expectedStatus, body, ApiUri.append(baseUrl, segments));
    }

    private byte[] execute(String method, int expectedStatus, byte[] body, URI uri) {
        return send(method, expectedStatus, expectedStatus, body, uri).body();
    }

    private HttpResponse<byte[]> send(String method, int expectedStatus, int alternateStatus, byte[] body, URI uri) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(requestTimeout).header("Accept", "application/json")
                .header("Authorization", "Bearer " + token);
        if (body != null) {
            builder.header("Content-Type", "application/json");
        }
        HttpRequest request = builder.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body)).build();
        HttpResponse<byte[]> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (HttpTimeoutException exception) {
            throw new CoolifyConnectionException("Coolify request timed out.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new CoolifyConnectionException("Coolify request was interrupted.", exception);
        } catch (IOException exception) {
            throw new CoolifyConnectionException("Could not communicate with Coolify.", exception);
        }
        String mediaType = response.headers().firstValue("Content-Type").orElse("")
                .split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
        boolean isJson = mediaType.equals("application/json")
                || (mediaType.startsWith("application/") && mediaType.endsWith("+json"));
        if (response.statusCode() != expectedStatus && response.statusCode() != alternateStatus) {
            throw isJson ? json.readApiError(response.statusCode(), response.body())
                    : new CoolifyApiException(response.statusCode());
        }
        if (!isJson) {
            throw new CoolifySerializationException();
        }
        return response;
    }

    @Override
    public String toString() {
        return "ApiTransport[configuration=redacted]";
    }
}
