package dev.joaoqueiroz.coolify4j;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import dev.joaoqueiroz.coolify4j.resource.database.CreateDatabaseRequest;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseEngine;
import dev.joaoqueiroz.coolify4j.resource.database.DeleteDatabaseOptions;
import dev.joaoqueiroz.coolify4j.resource.database.PostgresqlConfiguration;
import dev.joaoqueiroz.coolify4j.resource.database.StopDatabaseOptions;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackupRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatabaseRequestsTest {
    private CreateDatabaseRequest.Builder placement() {
        return CreateDatabaseRequest.builder(PostgresqlConfiguration.builder().password("private-secret").build())
                .projectUuid("project").serverUuid("server").environmentUuid("environment");
    }

    @Test
    void keepsCreationPrivateWithoutImplicitDeploymentAndRedactsBuilders() {
        var builder = placement();
        var request = builder.build();
        assertThat(request.isPublic()).isFalse();
        assertThat(request.instantDeploy()).isFalse();
        assertThat(request.configuration().engine()).isEqualTo(DatabaseEngine.POSTGRESQL);
        assertThat(request.toString()).doesNotContain("private-secret", "project");
        assertThat(builder.toString()).doesNotContain("private-secret", "project");
        assertThat(PostgresqlConfiguration.builder().password("private-secret").toString()).doesNotContain("private" +
                "-secret");
        assertThat(DeleteDatabaseOptions.defaults()).isEqualTo(new DeleteDatabaseOptions(false, false, false, false,
                false));
        assertThat(StopDatabaseOptions.defaults().dockerCleanup()).isFalse();
    }

    @Test
    void requiresProjectServerEnvironmentAndTypedEngineOptions() {
        assertThatIllegalArgumentException().isThrownBy(() -> CreateDatabaseRequest.builder(null)
                .projectUuid("project").serverUuid("server").environmentName("production").build());
        assertThatIllegalArgumentException().isThrownBy(() -> placement().serverUuid(null).build());
        assertThatIllegalArgumentException().isThrownBy(() -> placement().projectUuid(" ").build());
        assertThatIllegalArgumentException().isThrownBy(() -> placement().environmentUuid(null).build());
        assertThat(placement().environmentUuid(null).environmentName("Stage Blue").build().environmentName())
                .isEqualTo("Stage Blue");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1023, 65536})
    void rejectsPortsOutsideTheVerifiedPublicRange(int port) {
        assertThatIllegalArgumentException().isThrownBy(() -> placement().publicPort(port).build());
    }

    @Test
    void requiresAnExplicitPortForPublicAccessAndPositivePortTimeout() {
        assertThatIllegalArgumentException().isThrownBy(() -> placement().isPublic(true).build());
        assertThatIllegalArgumentException().isThrownBy(() -> placement().publicPortTimeout(0).build());
        assertThat(placement().isPublic(true).publicPort(1024).build().publicPort()).isEqualTo(1024);
        assertThat(placement().isPublic(true).publicPort(65535).build().publicPort()).isEqualTo(65535);
    }

    @Test
    void snapshotsTagsAndKeepsPreviouslyBuiltRequestsIndependent() {
        var tags = new ArrayList<>(List.of("catalog"));
        var builder = placement().tags(tags);
        var first = builder.build();
        tags.add("changed");
        var second = builder.isPublic(true).publicPort(54320).build();
        assertThat(first.tags()).containsExactly("catalog");
        assertThat(first.isPublic()).isFalse();
        assertThat(second.tags()).containsExactly("catalog", "changed");
        assertThat(second.isPublic()).isTrue();
        assertThatThrownBy(first.tags()::clear).isInstanceOf(UnsupportedOperationException.class);
        tags.add(null);
        assertThatIllegalArgumentException().isThrownBy(() -> builder.build());
    }

    @Test
    void keepsOmittedBackupFieldsDistinctFromExplicitNullFalseZeroAndEmptyLists() {
        var omitted = DatabaseBackupRequest.builder().enabled(false).build();
        assertThat(omitted.hasDatabasesToBackup()).isFalse();
        assertThat(omitted.hasS3StorageUuid()).isFalse();
        assertThat(omitted.backupNow()).isNull();

        var supplied = DatabaseBackupRequest.builder().databasesToBackup(null).s3StorageUuid(null)
                .s3StorageUuids(List.of()).backupNow(false).databaseBackupRetentionDaysS3(0).build();
        assertThat(supplied.hasDatabasesToBackup()).isTrue();
        assertThat(supplied.hasS3StorageUuid()).isTrue();
        assertThat(supplied.databasesToBackup()).isNull();
        assertThat(supplied.backupNow()).isFalse();
        assertThat(supplied.s3StorageUuids()).isEmpty();
        assertThat(supplied.databaseBackupRetentionDaysS3()).isZero();
    }

    @Test
    void snapshotsS3DestinationsAndRedactsAllBackupRequestText() {
        var destinations = new ArrayList<>(List.of("store-secret"));
        var builder = DatabaseBackupRequest.builder().saveS3(true).s3StorageUuids(destinations)
                .databasesToBackup("sensitive-selection");
        var request = builder.build();
        destinations.add("later");
        assertThat(request.s3StorageUuids()).containsExactly("store-secret");
        assertThatThrownBy(request.s3StorageUuids()::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(request.toString()).doesNotContain("store-secret", "sensitive-selection");
        assertThat(builder.toString()).doesNotContain("store-secret", "sensitive-selection");
    }

    private static Stream<DatabaseBackupRequest.Builder> invalidBackupSettings() {
        return Stream.of(
                DatabaseBackupRequest.builder(),
                DatabaseBackupRequest.builder().frequency(" "),
                DatabaseBackupRequest.builder().timeout(59),
                DatabaseBackupRequest.builder().timeout(36001),
                DatabaseBackupRequest.builder().missingBackupNotificationDays(-1),
                DatabaseBackupRequest.builder().missingBackupNotificationDays(366),
                DatabaseBackupRequest.builder().databaseBackupRetentionAmountLocally(-1),
                DatabaseBackupRequest.builder().databaseBackupRetentionDaysLocally(-1),
                DatabaseBackupRequest.builder().databaseBackupRetentionAmountS3(-1),
                DatabaseBackupRequest.builder().databaseBackupRetentionDaysS3(-1),
                DatabaseBackupRequest.builder().databaseBackupRetentionMaxStorageLocally(new BigDecimal("-0.1")),
                DatabaseBackupRequest.builder().databaseBackupRetentionMaxStorageS3(new BigDecimal("-0.1")),
                DatabaseBackupRequest.builder().saveS3(true),
                DatabaseBackupRequest.builder().saveS3(true).s3StorageUuids(List.of()),
                DatabaseBackupRequest.builder().saveS3(true).s3StorageUuid("a").s3StorageUuids(List.of("b")),
                DatabaseBackupRequest.builder().s3StorageUuids(List.of("a", "a")),
                DatabaseBackupRequest.builder().saveS3(false).disableLocalBackup(true)
        );
    }

    @ParameterizedTest
    @MethodSource("invalidBackupSettings")
    void rejectsInvalidOrConflictingBackupSettings(DatabaseBackupRequest.Builder builder) {
        assertThatIllegalArgumentException().isThrownBy(builder::build);
    }

    @Test
    void acceptsVerifiedBackupBoundariesAndDefersStateDependentValidation() {
        var request = DatabaseBackupRequest.builder().timeout(60).missingBackupNotificationDays(365)
                .disableLocalBackup(true).databaseBackupRetentionMaxStorageS3(BigDecimal.ZERO).build();
        assertThat(request.timeout()).isEqualTo(60);
        assertThat(request.saveS3()).isNull();
        assertThat(request.disableLocalBackup()).isTrue();
        assertThat(DatabaseBackupRequest.builder().timeout(36000).build().timeout()).isEqualTo(36000);
    }

    @Test
    void reportsNativeBackupCapabilitiesForExactlyTheSupportedRequestedEngines() {
        assertThat(List.of(DatabaseEngine.values())).filteredOn(DatabaseEngine::supportsScheduledBackups)
                .containsExactlyInAnyOrder(DatabaseEngine.POSTGRESQL, DatabaseEngine.MYSQL, DatabaseEngine.MARIADB,
                        DatabaseEngine.MONGODB, DatabaseEngine.CLICKHOUSE);
        assertThat(DatabaseEngine.REDIS.supportsScheduledBackups()).isFalse();
        assertThat(DatabaseEngine.KEYDB.supportsScheduledBackups()).isFalse();
        assertThat(DatabaseEngine.DRAGONFLY.supportsScheduledBackups()).isFalse();
    }
}
