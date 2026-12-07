package dev.joaoqueiroz.coolify4j.internal.http;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

class ApiUriTest {
    private final URI base = URI.create("https://coolify.example.com:8443/api/v1");

    @Test
    void encodesEachSegmentWithoutAllowingHostOrPathInjection() {
        URI result = ApiUri.append(base, "projects", "a/b ?#é%");

        assertThat(result).hasToString("https://coolify.example.com:8443/api/v1/projects/a%2Fb%20%3F%23%C3%A9%25");
        assertThat(result.getHost()).isEqualTo(base.getHost());
        assertThat(result.getPort()).isEqualTo(base.getPort());
        assertThat(result.getRawQuery()).isNull();
        assertThat(result.getRawFragment()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {".", ".."})
    void rejectsAmbiguousSegments(String segment) {
        assertThatIllegalArgumentException().isThrownBy(() -> ApiUri.append(base, segment));
    }

    @Test
    void rejectsRedirectEnabledTransports() {
        HttpClient redirecting = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build();
        assertThatIllegalArgumentException().isThrownBy(() ->
                new ApiTransport(redirecting, base, "test-only", Duration.ofSeconds(1)));
    }
}
