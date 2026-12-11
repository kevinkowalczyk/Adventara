package io.github.kevinkowalczyk.adventara.encounters.infrastructure.lifecycle;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterOutcomeService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterStatusQueryService;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterOutcomeRecorder;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataIntegrationTestConfig;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

@ActiveProfiles("player-data-persistence-test")
@ContextConfiguration(classes = EncounterLifecycleServiceIntegrationTest.TestConfig.class)
class EncounterLifecycleServiceIntegrationTest extends DatabaseIntegrationTest {
    private final UUID player = UUID.randomUUID();
    @Autowired
    private EncounterOutcomeRecorder lifecycle;
    @Autowired
    private EncounterStatusQuery statuses;
    @Autowired
    private PlayerDataPersistenceService persistence;

    @Autowired
    private PlayerLoadCoordinator playerLoads;
    @Autowired
    private EncounterDefinitionRepository definitions;
    @Autowired
    private EncounterDao dao;
    @Autowired
    private EncounterCache cache;

    @BeforeEach
    void setUp() {
        cache.getAllCached().forEach(snapshot -> persistence.remove(snapshot.player()));
        definitions.upsert(new EncounterDefinitionRecord("rescue"));
    }

    @Test
    void lifecycleOutcomes_ShouldPersistThroughLeaveAndRejoin() {
        // Arrange
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        // Act
        boolean failed = lifecycle.failEncounter(player, EncounterId.of("rescue"));
        persistence.saveDirtyPlayers().join();
        var failedPersisted = dao.readPlayerEncounters(player).statuses();
        boolean completed = lifecycle.completeEncounter(player, EncounterId.of("rescue"));
        persistence.saveAndRemove(player).join();
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        boolean downgraded = lifecycle.failEncounter(player, EncounterId.of("rescue"));
        // Assert
        assertThat(failed).isTrue();
        assertThat(failedPersisted).containsEntry(EncounterId.of("rescue"), EncounterStatus.FAILED);
        assertThat(completed).isTrue();
        assertThat(downgraded).isFalse();
        assertThat(statuses.allFor(player).statuses()).containsExactly(
                java.util.Map.entry(EncounterId.of("rescue"), EncounterStatus.COMPLETED));
        assertThat(dao.readPlayerEncounters(player).statuses()).containsEntry(EncounterId.of("rescue"), EncounterStatus.COMPLETED);
    }

    @Test
    void unloadedPlayer_ShouldNotBeRecreatedByLateOutcome() {
        // Arrange
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        persistence.saveAndRemove(player).join();
        // Act
        boolean completed = lifecycle.completeEncounter(player, EncounterId.of("rescue"));
        // Assert
        assertThat(completed).isFalse();
        assertThat(statuses.allFor(player).statuses()).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
    }

    @Profile("player-data-persistence-test")
    @Configuration(proxyBeanMethods = false)
    @Import({PlayerDataIntegrationTestConfig.class,
            EncounterOutcomeService.class, EncounterStatusQueryService.class})
    static class TestConfig {
        @Bean
        EventBus eventBus() {
            return new EventBus();
        }

        @Bean
        DomainEventPublisher domainEventPublisher(EventBus eventBus) {
            return new GreenrobotDomainEventPublisher(eventBus);
        }

        @Bean
        DomainEventSubscriptions domainEventSubscriptions(EventBus eventBus) {
            return new GreenrobotDomainEventSubscriptions(eventBus);
        }
    }
}
