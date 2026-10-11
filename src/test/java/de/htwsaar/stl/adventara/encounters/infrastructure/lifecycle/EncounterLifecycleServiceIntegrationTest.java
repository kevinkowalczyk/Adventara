package de.htwsaar.stl.adventara.encounters.infrastructure.lifecycle;

import de.htwsaar.stl.adventara.encounters.application.service.EncounterOutcomeService;
import de.htwsaar.stl.adventara.encounters.application.service.EncounterStatusQueryService;
import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDao;
import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterOutcomeRecorder;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCache;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.adventara.testsupport.PlayerDataIntegrationTestConfig;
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
    private EncounterDefinitionRepository definitions;
    @Autowired
    private EncounterDao dao;
    @Autowired
    private EncounterCache cache;

    @BeforeEach
    void setUp() {
        cache.getAllCached().keySet().forEach(persistence::remove);
        definitions.upsert(new EncounterDefinitionRecord("rescue"));
    }

    @Test
    void lifecycleOutcomes_ShouldPersistThroughLeaveAndRejoin() {
        // Arrange
        persistence.load(player).join();
        // Act
        boolean failed = lifecycle.failEncounter(player, "rescue");
        persistence.saveDirtyPlayers().join();
        var failedPersisted = dao.readPlayerEncounters(player);
        boolean completed = lifecycle.completeEncounter(player, "rescue");
        persistence.saveAndRemove(player).join();
        persistence.load(player).join();
        boolean downgraded = lifecycle.failEncounter(player, "rescue");
        // Assert
        assertThat(failed).isTrue();
        assertThat(failedPersisted).containsEntry("rescue", EncounterStatus.FAILED);
        assertThat(completed).isTrue();
        assertThat(downgraded).isFalse();
        assertThat(statuses.allFor(player)).containsExactly(
                java.util.Map.entry("rescue", EncounterStatus.COMPLETED));
        assertThat(dao.readPlayerEncounters(player)).containsEntry("rescue", EncounterStatus.COMPLETED);
    }

    @Test
    void unloadedPlayer_ShouldNotBeRecreatedByLateOutcome() {
        // Arrange
        persistence.load(player).join();
        persistence.saveAndRemove(player).join();
        // Act
        boolean completed = lifecycle.completeEncounter(player, "rescue");
        // Assert
        assertThat(completed).isFalse();
        assertThat(statuses.allFor(player)).isEmpty();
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
