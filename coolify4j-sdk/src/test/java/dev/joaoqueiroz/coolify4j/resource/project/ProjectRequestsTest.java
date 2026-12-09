package dev.joaoqueiroz.coolify4j.resource.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ProjectRequestsTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void creationRequiresANonblankName(String name) {
        assertThatIllegalArgumentException().isThrownBy(() -> new CreateProjectRequest(name, null))
                .withMessageNotContaining("secret");
    }

    @Test
    void rejectsAnUpdateWithNoFields() {
        assertThatIllegalArgumentException().isThrownBy(() -> UpdateProjectRequest.builder().build());
    }

    @Test
    void distinguishesOmittedFieldsFromNullAndKeepsSnapshots() {
        var builder = UpdateProjectRequest.builder().description(null);
        var first = builder.build();
        var second = builder.name("New").description("Updated").build();

        assertThat(first.hasName()).isFalse();
        assertThat(first.name()).isNull();
        assertThat(first.hasDescription()).isTrue();
        assertThat(first.description()).isNull();
        assertThat(second.hasName()).isTrue();
        assertThat(second.name()).isEqualTo("New");
        assertThat(second.description()).isEqualTo("Updated");
        var explicitNullName = UpdateProjectRequest.builder().name(null).build();
        assertThat(explicitNullName.hasName()).isTrue();
        assertThat(explicitNullName.hasDescription()).isFalse();
    }

    @Test
    void preservesValuesWithoutPretendingToValidateServerRules() {
        String name = "  Example  ";
        var request = new CreateProjectRequest(name, "");
        assertThat(request.name()).isEqualTo(name);
        assertThat(request.description()).isEmpty();
        assertThat(UpdateProjectRequest.builder().name("").build().name()).isEmpty();
    }

    @Test
    void representationsDoNotExposeRequestOrResponseContent() {
        String secret = "test-secret-value";
        var builder = UpdateProjectRequest.builder().name(secret).description(secret);
        assertThat(builder.toString()).doesNotContain(secret);
        assertThat(builder.build().toString()).doesNotContain(secret);
        assertThat(new CreateProjectRequest(secret, secret).toString()).doesNotContain(secret);
        assertThat(new CreateProjectResponse(secret).toString()).doesNotContain(secret);
        assertThat(new UpdateProjectResponse(secret, secret, secret).toString()).doesNotContain(secret);
        assertThat(new DeleteProjectResponse(secret).toString()).doesNotContain(secret);
    }
}
