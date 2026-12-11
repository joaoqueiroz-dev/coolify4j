package dev.joaoqueiroz.coolify4j;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;

import dev.joaoqueiroz.coolify4j.internal.application.DefaultApplications;
import dev.joaoqueiroz.coolify4j.internal.database.DefaultDatabases;
import dev.joaoqueiroz.coolify4j.internal.deployment.DefaultDeployments;
import dev.joaoqueiroz.coolify4j.internal.environment.DefaultEnvironments;
import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.internal.inventory.DefaultResources;
import dev.joaoqueiroz.coolify4j.internal.privatekey.DefaultPrivateKeys;
import dev.joaoqueiroz.coolify4j.internal.project.DefaultProjects;
import dev.joaoqueiroz.coolify4j.internal.server.DefaultServers;
import dev.joaoqueiroz.coolify4j.internal.service.DefaultServices;
import dev.joaoqueiroz.coolify4j.internal.team.DefaultTeams;
import dev.joaoqueiroz.coolify4j.resource.application.Applications;
import dev.joaoqueiroz.coolify4j.resource.database.Databases;
import dev.joaoqueiroz.coolify4j.resource.deployment.Deployments;
import dev.joaoqueiroz.coolify4j.resource.environment.Environments;
import dev.joaoqueiroz.coolify4j.resource.inventory.Resources;
import dev.joaoqueiroz.coolify4j.resource.privatekey.PrivateKeys;
import dev.joaoqueiroz.coolify4j.resource.project.Projects;
import dev.joaoqueiroz.coolify4j.resource.server.Servers;
import dev.joaoqueiroz.coolify4j.resource.service.Services;
import dev.joaoqueiroz.coolify4j.resource.team.Teams;

/**
 * Synchronous Coolify API client with immutable configuration.
 *
 * <p>Construction performs local validation only: it does not contact Coolify or
 * verify credentials. Resource operations execute requests on demand. Instances may be
 * shared between threads; builders are mutable and are not thread-safe.
 */
public final class CoolifyClient {
    private final URI baseUrl;
    private final String apiToken;
    private final Duration connectTimeout;
    private final Duration requestTimeout;
    private final PrivateKeys privateKeys;
    private final Projects projects;
    private final Applications applications;
    private final Environments environments;
    private final Servers servers;
    private final Deployments deployments;
    private final Teams teams;
    private final Databases databases;
    private final Services services;
    private final Resources resources;

    private CoolifyClient(Builder builder) {
        this(builder, null);
    }

    // Internal dependency-injection seam for trusted test TLS contexts.
    CoolifyClient(Builder builder, HttpClient httpClient) {
        this.baseUrl = normalizeBaseUrl(builder.baseUrl);
        this.apiToken = validateToken(builder.apiToken);
        this.connectTimeout = positiveDuration(builder.connectTimeout, "connectTimeout");
        this.requestTimeout = positiveDuration(builder.requestTimeout, "requestTimeout");
        HttpClient transport = httpClient == null
                ? HttpClient.newBuilder().connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER).build()
                : httpClient;
        ApiTransport api = new ApiTransport(transport, baseUrl, apiToken, requestTimeout);
        this.privateKeys = new DefaultPrivateKeys(api);
        this.projects = new DefaultProjects(api);
        this.applications = new DefaultApplications(api);
        this.environments = new DefaultEnvironments(api);
        this.servers = new DefaultServers(api);
        this.deployments = new DefaultDeployments(api);
        this.teams = new DefaultTeams(api);
        this.databases = new DefaultDatabases(api);
        this.services = new DefaultServices(api);
        this.resources = new DefaultResources(api);
    }

    /**
     * {@return thread-safe unified resource inventory sharing this transport}
     */
    public Resources resources() {
        return resources;
    }

    /**
     * {@return thread-safe service and environment-variable operations sharing this transport}
     */
    public Services services() {
        return services;
    }

    /**
     * {@return thread-safe standalone database and backup operations sharing this transport}
     */
    public Databases databases() {
        return databases;
    }

    /**
     * {@return thread-safe team operations sharing this client's transport}
     */
    public Teams teams() {
        return teams;
    }

    /**
     * {@return thread-safe private-key operations sharing this client's transport}
     */
    public PrivateKeys privateKeys() {
        return privateKeys;
    }

    /**
     * {@return thread-safe core application operations sharing this client's transport}
     */
    public Applications applications() {
        return applications;
    }

    /**
     * {@return thread-safe deployment operations sharing this client's transport}
     */
    public Deployments deployments() {
        return deployments;
    }

    /**
     * {@return thread-safe server operations sharing this client's transport}
     */
    public Servers servers() {
        return servers;
    }

    /**
     * Returns environment operations scoped explicitly by project on each call.
     *
     * @return thread-safe environment operations sharing this client's transport
     */
    public Environments environments() {
        return environments;
    }

    /**
     * Returns project operations sharing this client's transport and configuration.
     *
     * @return thread-safe project operations
     */
    public Projects projects() {
        return projects;
    }

    /**
     * Creates an independent builder with connection and request timeouts of
     * 5 and 30 seconds, respectively.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the normalized HTTPS API URL, ending in {@code /api/v1} without a trailing slash.
     *
     * @return the API base URL
     */
    public URI baseUrl() {
        return baseUrl;
    }

    /**
     * Returns the configured connection timeout.
     *
     * @return a positive duration
     */
    public Duration connectTimeout() {
        return connectTimeout;
    }

    /**
     * Returns the configured request timeout.
     *
     * @return a positive duration
     */
    public Duration requestTimeout() {
        return requestTimeout;
    }

    // Credentials are deliberately excluded from the public API.
    String apiToken() {
        return apiToken;
    }

    @Override
    public String toString() {
        return "CoolifyClient[configuration=redacted]";
    }

    private static URI normalizeBaseUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("baseUrl is required.");
        }
        try {
            URI uri = new URI(value);
            String path = uri.getRawPath();
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null
                    || uri.getPort() < -1 || uri.getPort() == 0 || uri.getPort() > 65535
                    || !(path.isEmpty() || path.equals("/")
                    || path.equals("/api/v1") || path.equals("/api/v1/"))) {
                throw new IllegalArgumentException("baseUrl must be an HTTPS instance URL or /api/v1 URL without " +
                        "credentials, query, or fragment.");
            }
            return new URI("https", null, uri.getHost().toLowerCase(Locale.ROOT),
                    uri.getPort(), "/api/v1", null, null);
        } catch (URISyntaxException ignored) {
            // Parser exceptions include their input, which may contain credentials.
            throw new IllegalArgumentException("baseUrl must be a valid HTTPS URL.");
        }
    }

    private static String validateToken(String token) {
        if (token == null || token.isEmpty()
                || token.chars().anyMatch(character -> character < 0x21 || character > 0x7e)) {
            throw new IllegalArgumentException("apiToken must contain non-whitespace printable ASCII characters.");
        }
        return token;
    }

    private static Duration positiveDuration(Duration duration, String name) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(name + " must be a positive duration.");
        }
        return duration;
    }

    /**
     * Mutable builder for an immutable client. Validation occurs in {@link #build()}.
     * Reusing a builder does not change clients already built from it.
     */
    public static final class Builder {
        private String baseUrl;
        private String apiToken;
        private Duration connectTimeout = Duration.ofSeconds(5);
        private Duration requestTimeout = Duration.ofSeconds(30);

        private Builder() {
        }

        /**
         * Sets the HTTPS instance URL or its {@code /api/v1} URL.
         * Other paths, user information, query strings, and fragments are rejected.
         *
         * @param baseUrl instance or API URL
         * @return this builder
         */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        /**
         * Sets the complete token as displayed by Coolify, without a Bearer prefix.
         * The value is preserved exactly; whitespace and non-printable or non-ASCII
         * characters are rejected. Credentials are not verified remotely.
         *
         * @param apiToken complete API token
         * @return this builder
         */
        public Builder apiToken(String apiToken) {
            this.apiToken = apiToken;
            return this;
        }

        /**
         * Sets the connection timeout; the default is 5 seconds.
         *
         * @param connectTimeout a non-null positive duration
         * @return this builder
         */
        public Builder connectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
            return this;
        }

        /**
         * Sets the request timeout; the default is 30 seconds.
         *
         * @param requestTimeout a non-null positive duration
         * @return this builder
         */
        public Builder requestTimeout(Duration requestTimeout) {
            this.requestTimeout = requestTimeout;
            return this;
        }

        /**
         * Validates configuration and constructs a client without network activity.
         *
         * @return an immutable client
         * @throws IllegalArgumentException if the URL, token, or timeouts are invalid
         */
        public CoolifyClient build() {
            return new CoolifyClient(this);
        }

        @Override
        public String toString() {
            return "CoolifyClient.Builder[configuration=redacted]";
        }
    }
}
