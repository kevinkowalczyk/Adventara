package io.github.kevinkowalczyk.adventara.encounters.infrastructure.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterOutcomeService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterStatusQueryService;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataPersistenceFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Map;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Outcome recording and status queries through the player-data lifecycle, without Spring. */
class EncounterLifecycleServiceIntegrationTest {

    private static final EncounterId RESCUE = EncounterId.of("rescue");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DSLContext dsl = database.dsl();
    private final PlayerDataPersistenceFixture fixture = PlayerDataPersistenceFixture.create(database);
    private final EncounterOutcomeService lifecycle = new EncounterOutcomeService(fixture.encounterCache,
            new GreenrobotDomainEventPublisher(new EventBus()));
    private final EncounterStatusQueryService statuses = new EncounterStatusQueryService(fixture.encounterCache);
    private final UUID player = UUID.randomUUID();

    EncounterLifecycleServiceIntegrationTest() {
        fixture.daos.encounterDefinitions.upsert(new EncounterDefinitionRecord(RESCUE.value()));
    }

    @Nested
    class OutcomesAcrossLeaveAndRejoin {

        @Test
        void persistThroughLeaveAndRejoin() {
            // Arrange
            PlayerLogins.joinAndLoad(fixture.coordinator, fixture.persistence, player).join();

            // Act
            boolean failed = lifecycle.failEncounter(player, RESCUE);
            fixture.persistence.saveDirtyPlayers().join();
            var failedPersisted = fixture.daos.encounters.readPlayerEncounters(player).statuses();
            boolean completed = lifecycle.completeEncounter(player, RESCUE);
            fixture.persistence.saveAndRemove(player).join();
            PlayerLogins.joinAndLoad(fixture.coordinator, fixture.persistence, player).join();
            boolean downgraded = lifecycle.failEncounter(player, RESCUE);

            // Assert
            assertThat(failed).isTrue();
            assertThat(failedPersisted).containsEntry(RESCUE, EncounterStatus.FAILED);
            assertThat(completed).isTrue();
            assertThat(downgraded).isFalse();
            assertThat(statuses.allFor(player).statuses()).containsExactly(
                    Map.entry(RESCUE, EncounterStatus.COMPLETED));
            assertThat(fixture.daos.encounters.readPlayerEncounters(player).statuses())
                    .containsEntry(RESCUE, EncounterStatus.COMPLETED);
        }
    }

    @Nested
    class LateOutcomeForUnloadedPlayer {

        @Test
        void isNotRecreatedAsARow() {
            // Arrange
            PlayerLogins.joinAndLoad(fixture.coordinator, fixture.persistence, player).join();
            fixture.persistence.saveAndRemove(player).join();

            // Act
            boolean completed = lifecycle.completeEncounter(player, RESCUE);

            // Assert
            assertThat(completed).isFalse();
            assertThat(statuses.allFor(player).statuses()).isEmpty();
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
        }
    }
}
