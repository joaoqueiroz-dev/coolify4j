package dev.joaoqueiroz.coolify4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceRequest;
import dev.joaoqueiroz.coolify4j.resource.service.CreateServiceResponse;
import dev.joaoqueiroz.coolify4j.resource.service.DeleteServiceOptions;
import dev.joaoqueiroz.coolify4j.resource.service.ServiceContainerUrl;
import dev.joaoqueiroz.coolify4j.resource.service.environmentvariable.ServiceEnvironmentVariableRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceRequestsTest {
    private static CreateServiceRequest.Builder creation() {
        return CreateServiceRequest.oneClick("future-template").projectUuid("project").serverUuid("server")
                .environmentUuid("environment");
    }

    @Test
    void fixesCreationSourceAndKeepsOptionalFieldsAbsent() {
        var oneClick = creation().build();
        var compose = CreateServiceRequest.dockerCompose("c2VydmljZXM6IHt9").projectUuid("project")
                .serverUuid("server").environmentName("production").build();

        assertThat(oneClick.type()).isEqualTo("future-template");
        assertThat(oneClick.dockerComposeRaw()).isNull();
        assertThat(oneClick.instantDeploy()).isFalse();
        assertThat(oneClick.forceDomainOverride()).isFalse();
        assertThat(oneClick.urls()).isNull();
        assertThat(oneClick.tags()).isNull();
        assertThat(oneClick.connectToDockerNetwork()).isNull();
        assertThat(oneClick.containerLabelEscapeEnabled()).isNull();
        assertThat(oneClick.redactAllEnvValuesInLogs()).isNull();
        assertThat(compose.type()).isNull();
        assertThat(compose.dockerComposeRaw()).isEqualTo("c2VydmljZXM6IHt9");
    }

    @Test
    void snapshotsCreationCollectionsAndBuilderState() {
        var tags = new ArrayList<>(List.of("automation"));
        var urls = new ArrayList<>(List.of(new ServiceContainerUrl("app", "https://example.test")));
        var builder = creation().tags(tags).urls(urls).description("first");
        var request = builder.build();
        tags.clear();
        urls.clear();
        builder.description("second").instantDeploy(true);

        assertThat(request.tags()).containsExactly("automation");
        assertThat(request.urls()).containsExactly(new ServiceContainerUrl("app", "https://example.test"));
        assertThat(request.description()).isEqualTo("first");
        assertThat(request.instantDeploy()).isFalse();
        assertThatThrownBy(request.tags()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(request.urls()::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void requiresPlacementAndAtLeastOneEnvironmentSelector() {
        assertThatIllegalArgumentException().isThrownBy(() -> CreateServiceRequest.oneClick("n8n").build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().projectUuid(null).build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().serverUuid(null).build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().environmentUuid(null).build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().environmentName(" ").build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().destinationUuid("..").build());
        assertThat(creation().environmentUuid(null).environmentName("Production West").build().environmentName())
                .isEqualTo("Production West");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\n"})
    void requiresNonblankCreationSources(String source) {
        assertThatIllegalArgumentException().isThrownBy(() -> CreateServiceRequest.oneClick(source));
        assertThatIllegalArgumentException().isThrownBy(() -> CreateServiceRequest.dockerCompose(source));
    }

    @Test
    void rejectsInvalidNamesTagsAndContainerAssignmentsWithoutExposingInput() {
        assertThatIllegalArgumentException().isThrownBy(() -> creation().name("a".repeat(256)).build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().tags(List.of("a")).build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().tags(Arrays.asList("valid", null)).build());
        assertThatIllegalArgumentException().isThrownBy(() -> creation().urls(Arrays.asList((ServiceContainerUrl) null))
                .build());
        assertThatIllegalArgumentException().isThrownBy(() -> new ServiceContainerUrl("", "https://example.test"));
        assertThatIllegalArgumentException().isThrownBy(() -> new ServiceContainerUrl("app", "\nsecret"))
                .withMessageNotContaining("secret");
    }

    @Test
    void snapshotsCreationAcknowledgementDomains() {
        var domains = new ArrayList<>(List.of("https://one.test,https://two.test"));
        var response = new CreateServiceResponse("stack", domains);
        domains.clear();

        assertThat(response.domains()).containsExactly("https://one.test,https://two.test");
        assertThatThrownBy(response.domains()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(DeleteServiceOptions.defaults()).isEqualTo(new DeleteServiceOptions(false, false, false, false,
                false));
    }

    @Test
    void distinguishesOmittedNullableAndEmptyVariableValuesAndSnapshotsBuilder() {
        var builder = ServiceEnvironmentVariableRequest.builder(" KEY ");
        var omitted = builder.build();
        var explicitNull = builder.value(null).comment(null).literal(false).build();
        var empty = builder.value("").comment("").shownOnce(true).build();

        assertThat(omitted.key()).isEqualTo(" KEY ");
        assertThat(omitted.hasValue()).isFalse();
        assertThat(omitted.hasComment()).isFalse();
        assertThat(omitted.literal()).isNull();
        assertThat(explicitNull.hasValue()).isTrue();
        assertThat(explicitNull.value()).isNull();
        assertThat(explicitNull.hasComment()).isTrue();
        assertThat(explicitNull.comment()).isNull();
        assertThat(explicitNull.literal()).isFalse();
        assertThat(explicitNull.shownOnce()).isNull();
        assertThat(empty.value()).isEmpty();
        assertThat(empty.comment()).isEmpty();
        assertThat(empty.shownOnce()).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a\nb", "secret\u0000"})
    void rejectsInvalidVariableKeysWithSafeDiagnostics(String key) {
        assertThatIllegalArgumentException().isThrownBy(() -> ServiceEnvironmentVariableRequest.builder(key).build())
                .withMessageNotContaining("secret");
    }

    @Test
    void validatesCommentLengthByUnicodeCharacters() {
        String supplementary = new String(Character.toChars(0x1f600));
        assertThat(ServiceEnvironmentVariableRequest.builder("KEY").comment(supplementary.repeat(256)).build()
                .comment()).isEqualTo(supplementary.repeat(256));
        assertThatIllegalArgumentException().isThrownBy(() ->
                ServiceEnvironmentVariableRequest.builder("KEY").comment(supplementary.repeat(257)).build());
    }

    @Test
    void redactsRequestBuilderAndUrlRepresentations() {
        var builder = CreateServiceRequest.dockerCompose("secret-compose").projectUuid("project")
                .serverUuid("server").environmentUuid("environment").description("secret-description");
        var variableBuilder = ServiceEnvironmentVariableRequest.builder("SECRET_KEY").value("secret-value")
                .comment("secret-comment");

        assertThat(builder.toString()).isEqualTo("CreateServiceRequest.Builder[content=redacted]");
        assertThat(builder.build().toString()).isEqualTo("CreateServiceRequest[content=redacted]");
        assertThat(variableBuilder.toString()).isEqualTo("ServiceEnvironmentVariableRequest.Builder[content=redacted]");
        assertThat(variableBuilder.build().toString()).isEqualTo("ServiceEnvironmentVariableRequest[content=redacted]");
        assertThat(new ServiceContainerUrl("secret-name", "https://secret.test").toString())
                .isEqualTo("ServiceContainerUrl[content=redacted]");
    }
}
