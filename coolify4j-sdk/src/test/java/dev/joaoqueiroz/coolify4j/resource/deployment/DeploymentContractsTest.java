package dev.joaoqueiroz.coolify4j.resource.deployment;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeploymentContractsTest {
    @Test
    void requiresOneSelectionAndValidOptionCombinations() {
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder().build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder()
                .resourceUuid("app").tag("stage").build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder()
                .tag("stage").pullRequestId(1).build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder()
                .resourceUuid("app").pullRequestId(0).build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder()
                .resourceUuid("app").pullRequestId(-1).build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder()
                .resourceUuid("app").dockerTag("preview").build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder()
                .resourceUuid("app").pullRequestId(1).dockerTag(" ").build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder()
                .resourceUuid("app").cancelPrevious(null).build());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a,b", "a\nb"})
    void rejectsAmbiguousOrMissingSelectorItems(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder().resourceUuid(value).build());
        assertThatIllegalArgumentException().isThrownBy(() -> TriggerDeploymentRequest.builder().tag(value).build());
    }

    @Test
    void usesConservativeDefaultsAndCopiesSelectionsAndBuilderState() {
        var ids = new ArrayList<>(List.of("first"));
        var builder = TriggerDeploymentRequest.builder().resourceUuids(ids);
        var first = builder.build();
        ids.set(0, "changed");
        var second = builder.force(true).cancelPrevious(CancelPreviousDeployments.BUILDING).build();
        assertThat(first.resourceUuids()).containsExactly("first");
        assertThat(first.force()).isFalse();
        assertThat(first.cancelPrevious()).isEqualTo(CancelPreviousDeployments.NONE);
        assertThat(second.resourceUuids()).containsExactly("changed");
        assertThatThrownBy(() -> first.resourceUuids().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void snapshotsResponseListsAndDistinguishesUnknownTriggerOutcome() {
        var executions = new ArrayList<>(List.of(new Deployment(null, "dep", "future", null, null, null)));
        var history = new DeploymentHistory(50L, executions);
        executions.clear();
        assertThat(history.deployments()).hasSize(1);
        assertThat(new DeploymentHistory(0L, List.of()).deployments()).isEmpty();

        var items = new ArrayList<>(List.of(new DeploymentTriggerResult("Unconfirmed", "resource", null)));
        var response = new TriggerDeploymentResponse(items);
        items.clear();
        assertThat(response.deployments()).hasSize(1);
        assertThat(response.deployments().get(0).hasDeploymentUuid()).isFalse();
        assertThat(new TriggerDeploymentResponse(List.of()).deployments()).isEmpty();
    }

    @Test
    void redactsRequestResponseAndExecutionText() {
        String secret = "sensitive-test-value";
        var builder = TriggerDeploymentRequest.builder().resourceUuid(secret).pullRequestId(1).dockerTag(secret);
        assertThat(builder.toString()).doesNotContain(secret);
        assertThat(builder.build().toString()).doesNotContain(secret);
        assertThat(new Deployment(1L, secret, secret, secret, 1L, secret).toString()).doesNotContain(secret);
        assertThat(new DeploymentTriggerResult(secret, secret, secret).toString()).doesNotContain(secret);
        assertThat(new CancelDeploymentResponse(secret, secret, secret).toString()).doesNotContain(secret);
        assertThat(new TriggerDeploymentResponse(List.of(new DeploymentTriggerResult(secret, null, null))).toString())
                .doesNotContain(secret);
    }
}
