package dev.joaoqueiroz.coolify4j.resource.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ServerRequestsTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void creationRequiresIpAndAnExistingKeyIdentifier(String missing) {
        assertThatIllegalArgumentException().isThrownBy(() ->
                CreateServerRequest.builder().ip(missing).privateKeyUuid("key").build());
        assertThatIllegalArgumentException().isThrownBy(() ->
                CreateServerRequest.builder().ip("host.example").privateKeyUuid(missing).build());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 65536})
    void validatesPortForCreateAndUpdate(int port) {
        assertThatIllegalArgumentException().isThrownBy(() -> CreateServerRequest.builder()
                .ip("host.example").privateKeyUuid("key").port(port).build());
        assertThatIllegalArgumentException().isThrownBy(() -> UpdateServerRequest.builder().port(port).build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"bad\nname", "bad\tname", "bad\u0000name"})
    void rejectsServerNameControlsWithoutEchoingNames(String name) {
        assertThatIllegalArgumentException().isThrownBy(() -> CreateServerRequest.builder()
                .ip("host.example").privateKeyUuid("key").name(name).build()).withMessageNotContaining(name);
        assertThatIllegalArgumentException().isThrownBy(() -> UpdateServerRequest.builder().name(name).build())
                .withMessageNotContaining(name);
    }

    @Test
    void updatesDistinguishNullFalseAndOmissionAndKeepIndependentSnapshots() {
        assertThatIllegalArgumentException().isThrownBy(() -> UpdateServerRequest.builder().build());
        var builder = UpdateServerRequest.builder().wildcardDomain(null).instantValidate(false);
        var first = builder.build();
        var second = builder.name("Changed").wildcardDomain("https://example.com").build();
        assertThat(first.hasWildcardDomain()).isTrue();
        assertThat(first.wildcardDomain()).isNull();
        assertThat(first.hasName()).isFalse();
        assertThat(first.hasInstantValidate()).isTrue();
        assertThat(first.instantValidate()).isFalse();
        assertThat(second.name()).isEqualTo("Changed");
        assertThat(first.name()).isNull();

        var createBuilder = CreateServerRequest.builder().ip("host.example").privateKeyUuid("key");
        var create = createBuilder.build();
        createBuilder.ip("other.example");
        assertThat(create.ip()).isEqualTo("host.example");
    }

    @Test
    void usesExplicitConservativeDeletionDefaultsAndImmutableOptions() {
        assertThat(DeleteServerOptions.defaults()).isEqualTo(new DeleteServerOptions(false, false, false, false));
        var builder = DeleteServerOptions.builder();
        var first = builder.build();
        var second = builder.force(true).removeResourcesFromServer(true).build();
        assertThat(first).isEqualTo(DeleteServerOptions.defaults());
        assertThat(second.force()).isTrue();
        assertThat(second.removeResourcesFromServer()).isTrue();
        assertThat(second.deleteFromProvider()).isFalse();
    }

    @Test
    void redactsAllRequestResponseAndServerRepresentations() {
        String secret = "test-secret-content";
        var create = CreateServerRequest.builder().ip(secret).privateKeyUuid(secret).sshHostKey(secret);
        var update = UpdateServerRequest.builder().ip(secret).description(secret);
        assertThat(create.toString()).doesNotContain(secret);
        assertThat(create.build().toString()).doesNotContain(secret);
        assertThat(update.toString()).doesNotContain(secret);
        assertThat(update.build().toString()).doesNotContain(secret);
        assertThat(new Server(1L, secret, secret, secret, secret, 22, secret).toString()).doesNotContain(secret);
        assertThat(new CreateServerResponse(secret).toString()).doesNotContain(secret);
        assertThat(new UpdateServerResponse(secret).toString()).doesNotContain(secret);
        assertThat(new DeleteServerResponse(secret).toString()).doesNotContain(secret);
    }
}
