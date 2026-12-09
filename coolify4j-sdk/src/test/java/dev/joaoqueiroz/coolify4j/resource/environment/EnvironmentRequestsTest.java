package dev.joaoqueiroz.coolify4j.resource.environment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class EnvironmentRequestsTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void creationRequiresANonblankName(String name) {
        assertThatIllegalArgumentException().isThrownBy(() -> new CreateEnvironmentRequest(name))
                .withMessageNotContaining("secret");
    }

    @Test
    void rejectsAnUpdateWithNoFields() {
        assertThatIllegalArgumentException().isThrownBy(() -> UpdateEnvironmentRequest.builder().build());
    }

    @Test
    void distinguishesOmittedFieldsFromNullAndKeepsSnapshots() {
        var builder = UpdateEnvironmentRequest.builder().description(null);
        var first = builder.build();
        var second = builder.name("New").description("Updated").build();

        assertThat(first.hasName()).isFalse();
        assertThat(first.name()).isNull();
        assertThat(first.hasDescription()).isTrue();
        assertThat(first.description()).isNull();
        assertThat(second.hasName()).isTrue();
        assertThat(second.name()).isEqualTo("New");
        assertThat(second.description()).isEqualTo("Updated");
        var explicitNullName = UpdateEnvironmentRequest.builder().name(null).build();
        assertThat(explicitNullName.hasName()).isTrue();
        assertThat(explicitNullName.hasDescription()).isFalse();
    }

    @Test
    void representationsDoNotExposeRequestOrResponseContent() {
        String secret = "test-secret-value";
        var builder = UpdateEnvironmentRequest.builder().name(secret).description(secret);
        assertThat(builder.toString()).doesNotContain(secret);
        assertThat(builder.build().toString()).doesNotContain(secret);
        assertThat(new CreateEnvironmentRequest(secret).toString()).doesNotContain(secret);
        assertThat(new CreateEnvironmentResponse(secret).toString()).doesNotContain(secret);
        assertThat(new UpdateEnvironmentResponse(secret, secret, secret).toString()).doesNotContain(secret);
        assertThat(new DeleteEnvironmentResponse(secret).toString()).doesNotContain(secret);
    }
}
