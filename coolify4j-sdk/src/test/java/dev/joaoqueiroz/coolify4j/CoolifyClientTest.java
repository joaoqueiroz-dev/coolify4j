package dev.joaoqueiroz.coolify4j;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CoolifyClientTest {
    private static final String TOKEN = "42|test-secret";

    private CoolifyClient.Builder validBuilder() {
        return CoolifyClient.builder().baseUrl("https://coolify.example.com").apiToken(TOKEN);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://coolify.example.com", "https://coolify.example.com/",
            "https://coolify.example.com/api/v1", "https://coolify.example.com/api/v1/",
            "HTTPS://COOLIFY.EXAMPLE.COM"
    })
    void normalizesInstanceAndApiUrls(String input) {
        CoolifyClient client = validBuilder().baseUrl(input).build();

        assertThat(client.baseUrl()).hasToString("https://coolify.example.com/api/v1");
        assertThat(client.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(client.requestTimeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(client.apiToken()).isEqualTo(TOKEN);
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://coolify.example.com:8443", "https://[::1]:8443"})
    void preservesExplicitPortAndIpv6Host(String input) {
        assertThat(validBuilder().baseUrl(input).build().baseUrl())
                .hasToString(input + "/api/v1");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ", "coolify.example.com", "/api/v1", "http://coolify.example.com",
            "ftp://coolify.example.com", "https://", "https:opaque",
            "https://coolify.example.com/other", "https://coolify.example.com/api/v2",
            "https://coolify.example.com/api/v1/../other",
            "https://coolify.example.com/%61pi/v1",
            "https://user:secret@coolify.example.com",
            "https://coolify.example.com?token=secret", "https://coolify.example.com#secret",
            "https://coolify.example.com?", "https://coolify.example.com#",
            "https://coolify.example.com:0", "https://coolify.example.com:65536",
            "https://coolify.example.com:invalid", "https://bad host"
    })
    void rejectsInvalidOrUnsafeUrls(String input) {
        assertThatIllegalArgumentException().isThrownBy(() -> validBuilder().baseUrl(input).build())
                .withMessageStartingWith("baseUrl");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", " token", "token ", "Bearer token", "token\r\nInjected: value", "token\t", "token" +
            "\u007f", "tökén"})
    void rejectsMissingOrUnsafeTokens(String input) {
        assertThatIllegalArgumentException().isThrownBy(() -> validBuilder().apiToken(input).build())
                .withMessageStartingWith("apiToken");
    }

    @Test
    void requiresBaseUrlAndToken() {
        assertThatIllegalArgumentException().isThrownBy(() -> CoolifyClient.builder().apiToken(TOKEN).build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                CoolifyClient.builder().baseUrl("https://coolify.example.com").build());
    }

    @Test
    void validatesBothTimeouts() {
        for (Duration duration : new Duration[]{null, Duration.ZERO, Duration.ofNanos(-1)}) {
            assertThatIllegalArgumentException().isThrownBy(() ->
                    validBuilder().connectTimeout(duration).build()).withMessageStartingWith("connectTimeout");
            assertThatIllegalArgumentException().isThrownBy(() ->
                    validBuilder().requestTimeout(duration).build()).withMessageStartingWith("requestTimeout");
        }
    }

    @Test
    void supportsCustomTimeoutsAndDoesNotMutateExistingClients() {
        CoolifyClient.Builder builder = validBuilder()
                .connectTimeout(Duration.ofSeconds(2)).requestTimeout(Duration.ofSeconds(12));
        CoolifyClient first = builder.build();
        CoolifyClient second = builder.baseUrl("https://other.example.com")
                .apiToken("43|other-test-secret").connectTimeout(Duration.ofSeconds(3))
                .requestTimeout(Duration.ofSeconds(15)).build();

        assertThat(first.baseUrl()).hasToString("https://coolify.example.com/api/v1");
        assertThat(first.apiToken()).isEqualTo(TOKEN);
        assertThat(first.connectTimeout()).isEqualTo(Duration.ofSeconds(2));
        assertThat(first.requestTimeout()).isEqualTo(Duration.ofSeconds(12));
        assertThat(second.baseUrl()).hasToString("https://other.example.com/api/v1");
        assertThat(second.apiToken()).isEqualTo("43|other-test-secret");
        assertThat(second.connectTimeout()).isEqualTo(Duration.ofSeconds(3));
        assertThat(second.requestTimeout()).isEqualTo(Duration.ofSeconds(15));
    }

    @Test
    void keepsSecretsOutOfTextAndParserFailures() {
        CoolifyClient.Builder builder = validBuilder();
        assertThat(builder.toString()).doesNotContain(TOKEN);
        assertThat(builder.build().toString()).doesNotContain(TOKEN);

        assertThatIllegalArgumentException().isThrownBy(() ->
                        builder.baseUrl("https://user:" + TOKEN + "@bad host").build())
                .withMessageNotContaining(TOKEN).withNoCause();
        assertThatIllegalArgumentException().isThrownBy(() ->
                        validBuilder().apiToken(TOKEN + "\r\n").build())
                .withMessageNotContaining(TOKEN).withNoCause();
    }
}
