package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.PlayerPositionSource;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.LocationVisitEventListener;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LocationVisitServiceTest {

    private static final QuestId SCOUT_ID = QuestId.of("scout_watchtower");
    private static final ObjectiveKey TOWER_KEY = ObjectiveKey.of("reach_the_watchtower");
    private static final QuestArea WATCHTOWER = new QuestArea(
            "world", 100, -50, 10, Optional.of("Old Watchtower"));

    private final EventBus bus = new EventBus();
    private final GreenrobotDomainEventPublisher publisher = new GreenrobotDomainEventPublisher(bus);
    private final InMemoryQuestLogRepository logs = new InMemoryQuestLogRepository();
    private final QuestCatalogQuery catalog = mock(QuestCatalogQuery.class);
    private final QuestProgressService progressService = new QuestProgressService(logs, catalog, publisher);
    private final QuestStatusQueryService statusService = new QuestStatusQueryService(logs);
    private final AtomicReference<Optional<WorldPosition>> currentPosition = new AtomicReference<>(Optional.empty());
    private final PlayerPositionSource positions = player -> currentPosition.get();

    private Quest scoutQuest;
    private LocationVisitService visitService;
    private LocationVisitEventListener eventListener;

    @BeforeEach
    void setUp() {
        scoutQuest = Quest.builder()
                .id(SCOUT_ID)
                .name("Scout the Old Watchtower")
                .objectives(List.of(new VisitLocationObjective(
                        TOWER_KEY, "Scout the Old Watchtower", WATCHTOWER)))
                .build();
        when(catalog.allQuests()).thenReturn(Map.of(SCOUT_ID, scoutQuest));
        when(catalog.getQuest(SCOUT_ID)).thenReturn(Optional.of(scoutQuest));
        visitService = new LocationVisitService(catalog, statusService, progressService, progressService, positions);
        eventListener = new LocationVisitEventListener(mock(DomainEventSubscriptions.class), visitService);
        bus.register(eventListener);
    }

    @AfterEach
    void tearDown() {
        bus.unregister(eventListener);
    }

    @Nested
    class Arrival {

        @Test
        void countsOnceOnArrivalAndIgnoresReEntryAndOtherWorlds() {
            // Arrange
            UUID player = UUID.randomUUID();
            Quest secondObjectiveQuest = Quest.builder()
                    .id(QuestId.of("two_towers"))
                    .objectives(List.of(
                            new VisitLocationObjective(ObjectiveKey.of("north"), "North Tower", WATCHTOWER),
                            new VisitLocationObjective(ObjectiveKey.of("south"), "South Tower",
                                    new QuestArea("world", 300, 300, 10))))
                    .build();
            when(catalog.allQuests()).thenReturn(Map.of(
                    SCOUT_ID, scoutQuest, secondObjectiveQuest.id(), secondObjectiveQuest));
            when(catalog.getQuest(secondObjectiveQuest.id())).thenReturn(Optional.of(secondObjectiveQuest));
            visitService = new LocationVisitService(
                    catalog, statusService, progressService, progressService, positions);
            bus.unregister(eventListener);
            eventListener = new LocationVisitEventListener(mock(DomainEventSubscriptions.class), visitService);
            bus.register(eventListener);

            logs.store(QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(secondObjectiveQuest.id(), QuestStatus.ACTIVE)),
                    PlayerQuestProgress.empty(player), List.of()));
            currentPosition.set(Optional.of(new WorldPosition("world", 0, 0)));
            visitService.onPlayerLoaded(player);

            // Act
            visitService.recordArrival(player, new WorldPosition("world_nether", 100, -50));
            visitService.recordArrival(player, new WorldPosition("world", 110.01, -50));
            visitService.recordArrival(player, new WorldPosition("world", 110, -50));
            visitService.recordArrival(player, new WorldPosition("world", 0, 0));
            visitService.recordArrival(player, new WorldPosition("world", 100, -50));

            // Assert
            QuestLog log = logs.find(player).orElseThrow();
            assertThat(log.amountOf(secondObjectiveQuest.id(), ObjectiveKey.of("north"))).isEqualTo(1);
            assertThat(log.amountOf(secondObjectiveQuest.id(), ObjectiveKey.of("south"))).isZero();
            assertThat(log.statusOf(secondObjectiveQuest.id())).contains(QuestStatus.ACTIVE);
            assertThat(visitService.hasOpenObjectives(player)).isTrue();
        }

        @Test
        void stopsTrackingOnceLastVisitObjectiveCompletes() {
            // Arrange
            UUID player = UUID.randomUUID();
            logs.store(QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(SCOUT_ID, QuestStatus.ACTIVE)),
                    PlayerQuestProgress.empty(player), List.of()));
            currentPosition.set(Optional.of(new WorldPosition("world", 0, 0)));
            visitService.onPlayerLoaded(player);
            assertThat(visitService.hasOpenObjectives(player)).isTrue();

            // Act
            visitService.recordArrival(player, new WorldPosition("world", 100, -50));

            // Assert
            QuestLog log = logs.find(player).orElseThrow();
            assertThat(log.statusOf(SCOUT_ID)).contains(QuestStatus.READY);
            assertThat(visitService.hasOpenObjectives(player)).isFalse();
        }

        @Test
        void skipsProgressRecordingWhenPlayerHasNoOpenVisitObjectives() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestProgressService spyRecorder = mock(QuestProgressService.class);
            LocationVisitService isolated = new LocationVisitService(
                    catalog, statusService, progressService, spyRecorder, positions);

            // Act
            isolated.recordArrival(player, new WorldPosition("world", 100, -50));

            // Assert
            assertThat(isolated.hasOpenObjectives(player)).isFalse();
            verifyNoInteractions(spyRecorder);
        }

        @Test
        void recordsProgressOnlyForPositionsInsideAnOpenArea() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestProgressService recorder = mock(QuestProgressService.class);
            LocationVisitService isolated = new LocationVisitService(
                    catalog, statusService, progressService, recorder, positions);
            logs.store(QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(SCOUT_ID, QuestStatus.ACTIVE)),
                    PlayerQuestProgress.empty(player), List.of()));
            currentPosition.set(Optional.of(new WorldPosition("world", 0, 0)));
            isolated.onPlayerLoaded(player);
            WorldPosition onBoundary = new WorldPosition("world", 110, -50);

            // Act
            isolated.recordArrival(player, new WorldPosition("world", 110.01, -50));
            isolated.recordArrival(player, new WorldPosition("world_nether", 100, -50));
            isolated.recordArrival(player, onBoundary);

            // Assert
            verify(recorder).onLocationVisit(player, onBoundary);
            verifyNoMoreInteractions(recorder);
        }
    }

    @Nested
    class Lifecycle {

        @Test
        void countsWhenActivatedInsideTheArea() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestLog log = QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(SCOUT_ID, QuestStatus.UNLOCKED)),
                    PlayerQuestProgress.empty(player), List.of());
            logs.store(log);
            currentPosition.set(Optional.of(new WorldPosition("world", 105, -50)));

            // Act
            assertThat(log.activate(scoutQuest)).isTrue();
            log.pullEvents().forEach(publisher::publish);

            // Assert
            assertThat(logs.find(player).orElseThrow().statusOf(SCOUT_ID)).contains(QuestStatus.READY);
            assertThat(visitService.hasOpenObjectives(player)).isFalse();
        }

        @Test
        void countsOnLoginWhenQuestIsAlreadyActiveInsideTheArea() {
            // Arrange
            UUID player = UUID.randomUUID();
            logs.store(QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(SCOUT_ID, QuestStatus.ACTIVE)),
                    PlayerQuestProgress.empty(player), List.of()));
            currentPosition.set(Optional.of(new WorldPosition("world", 100, -40)));

            // Act
            visitService.onPlayerLoaded(player);

            // Assert
            assertThat(logs.find(player).orElseThrow().statusOf(SCOUT_ID)).contains(QuestStatus.READY);
            assertThat(visitService.hasOpenObjectives(player)).isFalse();
        }

        @Test
        void clearsTrackingStateOnPlayerLeft() {
            // Arrange
            UUID player = UUID.randomUUID();
            logs.store(QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(SCOUT_ID, QuestStatus.ACTIVE)),
                    PlayerQuestProgress.empty(player), List.of()));
            currentPosition.set(Optional.of(new WorldPosition("world", 0, 0)));
            visitService.onPlayerLoaded(player);
            assertThat(visitService.hasOpenObjectives(player)).isTrue();

            // Act
            visitService.onPlayerLeft(player);

            // Assert
            assertThat(visitService.hasOpenObjectives(player)).isFalse();
        }
    }
}
