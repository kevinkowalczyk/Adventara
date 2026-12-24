package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class QuestProgressServiceUnitTest {

    private static final WorldPosition DEATH_POSITION = new WorldPosition("world", 0, 0);

    private static final QuestId QUEST_KEY = QuestId.of("defend_the_village_watch");
    private static final ObjectiveKey OBJECTIVE_KEY = ObjectiveKey.of("night_patrol");
    private static final int REQUIRED_PROGRESS = 10;
    private static final int INITIAL_PROGRESS = 0;
    private static final int HALF_PROGRESS = REQUIRED_PROGRESS / 2;

    private final UUID playerId = UUID.randomUUID();
    private final QuestLogRepository logs = mock(QuestLogRepository.class);
    private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);
    private final QuestCatalogQuery catalog = mock(QuestCatalogQuery.class);
    private final QuestProgressService service = new QuestProgressService(logs, catalog, eventPublisher);

    @Nested
    class ProgressOf {

        @Test
        void returnsAnImmutableCopyOfTheActiveQuestProgress() {
            // Arrange
            Quest quest = deliveryQuest();
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OBJECTIVE_KEY, HALF_PROGRESS);

            // Act
            Map<ObjectiveKey, Integer> progress = service.progressOf(playerId, QUEST_KEY);

            // Assert
            assertThat(progress).containsExactlyEntriesOf(Map.of(OBJECTIVE_KEY, HALF_PROGRESS));
            assertThatThrownBy(() -> progress.put(OBJECTIVE_KEY, REQUIRED_PROGRESS))
                    .as("callers must not be able to mutate the log")
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void returnsEmptyMapWhenQuestIsNotActive() {
            // Arrange
            QuestLog log = QuestLog.empty(playerId);
            log.overrideStatus(deliveryQuest(), QuestStatus.LOCKED);
            when(logs.find(playerId)).thenReturn(Optional.of(log));

            // Act
            Map<ObjectiveKey, Integer> progress = service.progressOf(playerId, QUEST_KEY);

            // Assert
            assertThat(progress)
                    .as("a quest that is not active should expose no progress")
                    .isEmpty();
        }
    }

    @Nested
    class CurrentProgress {

        @Test
        void returnsZeroForMissingObjective() {
            // Arrange
            Quest quest = deliveryQuest();
            activeLog(quest).addDeliveryProgress(quest, OBJECTIVE_KEY, HALF_PROGRESS);

            // Act
            int currentProgress = service.currentProgress(playerId, QUEST_KEY, ObjectiveKey.of("missing_objective"));

            // Assert
            assertThat(currentProgress)
                    .as("an unknown objective should have no progress")
                    .isZero();
        }

        @Test
        void returnsStoredNonZeroAmount() {
            // Arrange
            Quest quest = deliveryQuest();
            activeLog(quest).addDeliveryProgress(quest, OBJECTIVE_KEY, HALF_PROGRESS);

            // Act
            int currentProgress = service.currentProgress(playerId, QUEST_KEY, OBJECTIVE_KEY);

            // Assert
            assertThat(currentProgress)
                    .as("current progress should preserve the stored amount")
                    .isEqualTo(HALF_PROGRESS);
        }
    }

    @Nested
    class AllProgressOf {

        @Test
        void returnsSnapshotsOfTheActiveQuestProgress() {
            // Arrange
            Quest quest = deliveryQuest();
            activeLog(quest).addDeliveryProgress(quest, OBJECTIVE_KEY, HALF_PROGRESS);

            // Act
            PlayerQuestProgress progress = service.allProgressOf(playerId);

            // Assert
            assertThat(progress.quests()).as("all active quest progress should be returned")
                    .containsOnlyKeys(QUEST_KEY);
            assertThat(progress.amountsOf(QUEST_KEY)).as("objective counts should be returned as a snapshot")
                    .containsExactlyEntriesOf(Map.of(OBJECTIVE_KEY, HALF_PROGRESS));
        }

        @Test
        void returnsAnEmptySnapshotForAPlayerWithoutLog() {
            // Act
            PlayerQuestProgress progress = service.allProgressOf(playerId);

            // Assert
            assertThat(progress.isEmpty()).isTrue();
            assertThat(progress.player()).isEqualTo(playerId);
        }
    }

    @Nested
    class OnEntityKill {

        @ParameterizedTest
        @CsvSource({"world, 0, 0, 1", "world, 6, 8, 1", "world, 10.01, 0, 0",
                "world, 8, 8, 0", "other, 0, 0, 0"})
        void updatesOnlyMatchingAreaObjectives(String world, double x, double z, int expected) {
            // Arrange
            Quest quest = Quest.builder()
                    .id(QUEST_KEY)
                    .objectives(List.of(new EntityKillObjective(OBJECTIVE_KEY, "Village",
                            EnemyKey.minecraft("zombie"), REQUIRED_PROGRESS,
                            Optional.of(new QuestArea("world", 0, 0, 10)))))
                    .build();
            QuestLog log = activeLog(quest);

            // Act
            service.onEntityKill(playerId, EnemyKey.minecraft("zombie"), new WorldPosition(world, x, z));

            // Assert
            assertThat(log.amountOf(QUEST_KEY, OBJECTIVE_KEY)).isEqualTo(expected);
            verify(logs, times(expected)).changed(log);
            if (expected == 1) {
                assertPublishedEvents(ProgressUpdatedEvent.class);
            } else {
                verifyNoInteractions(eventPublisher);
            }
        }

        @Test
        void rejectsMissingDeathPosition() {
            // Act & Assert
            assertThatThrownBy(() -> service.onEntityKill(
                    playerId, EnemyKey.minecraft("zombie"), null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("deathPosition");

            verifyNoInteractions(logs, eventPublisher);
        }
    }

    @Nested
    class HandleProgress {

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void marksDirtyAndPublishesUpdateWhenObjectiveProgressChanges(boolean entityKill) {
            // Arrange
            Quest quest = questFor(entityKill);
            QuestLog log = activeLog(quest);

            // Act
            handleProgress(entityKill);

            // Assert
            assertThat(log.amountOf(QUEST_KEY, OBJECTIVE_KEY)).isEqualTo(1);
            verify(logs).changed(log);
            assertPublishedEvents(ProgressUpdatedEvent.class);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void marksDirtyAndPublishesMilestoneBeforeTheUpdateWhenAMilestoneIsReached(boolean entityKill) {
            // Arrange
            Quest quest = questFor(entityKill);
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OBJECTIVE_KEY, HALF_PROGRESS - 1);
            log.pullEvents();

            // Act
            handleProgress(entityKill);

            // Assert
            verify(logs).changed(log);
            assertPublishedEvents(ObjectiveProgressMilestoneEvent.class, ProgressUpdatedEvent.class);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void publishesMilestoneUpdateStatusAndReadinessOnceWhenProgressCompletesQuest(boolean entityKill) {
            // Arrange
            Quest quest = questFor(entityKill);
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OBJECTIVE_KEY, REQUIRED_PROGRESS - 1);
            log.pullEvents();

            // Act
            handleProgress(entityKill);

            // Assert
            assertThat(log.statusOf(QUEST_KEY)).contains(QuestStatus.READY);
            verify(logs).changed(log);
            assertPublishedEvents(
                    ObjectiveProgressMilestoneEvent.class,
                    ProgressUpdatedEvent.class,
                    QuestStatusUpdatedEvent.class,
                    QuestReadyEvent.class);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void doesNotMarkDirtyOrPublishEventsWhenNothingChanges(boolean entityKill) {
            // Arrange
            Quest quest = questFor(entityKill);
            activeLog(quest);

            // Act
            service.onEntityKill(playerId, EnemyKey.minecraft("skeleton"), DEATH_POSITION);
            service.onBlockBreak(playerId, new BlockSource(BlockKey.minecraft("stone"), true, false));

            // Assert
            verify(logs, never()).changed(any());
            verifyNoInteractions(eventPublisher);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void ignoresActiveQuestsWithoutDefinition(boolean entityKill) {
            // Arrange
            QuestLog log = QuestLog.empty(playerId);
            log.overrideStatus(questFor(entityKill), QuestStatus.ACTIVE);
            log.pullEvents();
            when(logs.find(playerId)).thenReturn(Optional.of(log));
            when(catalog.getQuest(QUEST_KEY)).thenReturn(Optional.empty());

            // Act
            handleProgress(entityKill);

            // Assert
            assertThat(log.amountOf(QUEST_KEY, OBJECTIVE_KEY)).isZero();
            verify(logs, never()).changed(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void ignoresQuestsThatAreNotActive() {
            // Arrange
            Quest quest = questFor(true);
            QuestLog log = QuestLog.empty(playerId);
            log.overrideStatus(quest, QuestStatus.LOCKED);
            log.pullEvents();
            when(logs.find(playerId)).thenReturn(Optional.of(log));
            when(catalog.getQuest(QUEST_KEY)).thenReturn(Optional.of(quest));

            // Act
            handleProgress(true);

            // Assert
            assertThat(log.progressOf(QUEST_KEY)).isEmpty();
            verify(logs, never()).changed(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class OnBlockBreak {

        @Test
        void doesNotIncreaseDeliveryObjective() {
            // Arrange
            Quest quest = deliveryQuest();
            QuestLog log = activeLog(quest);

            // Act
            service.onBlockBreak(playerId, new BlockSource(BlockKey.minecraft("oak_log"), true, false));

            // Assert
            assertThat(log.amountOf(QUEST_KEY, OBJECTIVE_KEY)).isEqualTo(INITIAL_PROGRESS);
            verify(logs, never()).changed(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class AddDeliveryProgress {

        @Test
        void accumulatesPartialDeliveriesAndCapsAtRequiredAmount() {
            // Arrange
            Quest quest = deliveryQuest();
            QuestLog log = activeLog(quest);

            // Act
            service.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, HALF_PROGRESS);

            // Assert
            assertThat(log.amountOf(QUEST_KEY, OBJECTIVE_KEY)).isEqualTo(HALF_PROGRESS);
            assertPublishedEvents(ObjectiveProgressMilestoneEvent.class, ProgressUpdatedEvent.class);

            // Act
            service.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, REQUIRED_PROGRESS);

            // Assert
            assertThat(log.statusOf(QUEST_KEY)).contains(QuestStatus.READY);
            assertThat(log.progressOf(QUEST_KEY)).as("a ready quest drops its progress").isEmpty();
            verify(logs, times(2)).changed(log);
            assertPublishedEvents(
                    ObjectiveProgressMilestoneEvent.class,
                    ProgressUpdatedEvent.class,
                    ObjectiveProgressMilestoneEvent.class,
                    ProgressUpdatedEvent.class,
                    QuestStatusUpdatedEvent.class,
                    QuestReadyEvent.class
            );
        }

        @Test
        void ignoresUnknownObjectiveWithoutCreatingProgress() {
            // Arrange
            activeLog(deliveryQuest());

            // Act
            service.addDeliveryProgress(playerId, QUEST_KEY, ObjectiveKey.of("missing_objective"), HALF_PROGRESS);

            // Assert
            verify(logs, never()).changed(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void changesOnlyRequestedObjective() {
            // Arrange
            ObjectiveKey otherObjectiveKey = ObjectiveKey.of("other_delivery");
            Quest quest = twoDeliveryObjectives(otherObjectiveKey);
            QuestLog log = activeLog(quest);

            // Act
            service.addDeliveryProgress(playerId, QUEST_KEY, otherObjectiveKey, HALF_PROGRESS);

            // Assert
            assertThat(log.amountOf(QUEST_KEY, OBJECTIVE_KEY))
                    .as("the first objective should remain unchanged")
                    .isZero();
            assertThat(log.amountOf(QUEST_KEY, otherObjectiveKey))
                    .as("only the selected objective should gain progress")
                    .isEqualTo(HALF_PROGRESS);
            verify(logs).changed(log);
        }

        @Test
        void ignoresZeroAmountWithoutPublishingEvents() {
            // Arrange
            QuestLog log = activeLog(deliveryQuest());

            // Act
            service.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, 0);

            // Assert
            assertThat(log.amountOf(QUEST_KEY, OBJECTIVE_KEY))
                    .as("zero delivery should leave objective progress unchanged")
                    .isZero();
            verify(logs, never()).changed(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void ignoresMissingQuestDefinitions() {
            // Act
            service.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, 1);

            // Assert
            verifyNoInteractions(eventPublisher);
        }
    }

    /** Creates a log in which the quest is active, with the definition available to the service. */
    private QuestLog activeLog(Quest quest) {
        QuestLog log = QuestLog.empty(playerId);
        log.overrideStatus(quest, QuestStatus.ACTIVE);
        log.pullEvents();
        when(logs.find(playerId)).thenReturn(Optional.of(log));
        when(catalog.getQuest(QUEST_KEY)).thenReturn(Optional.of(quest));
        return log;
    }

    private void handleProgress(boolean entityKill) {
        if (entityKill) {
            service.onEntityKill(playerId, EnemyKey.minecraft("zombie"), DEATH_POSITION);
        } else {
            service.onBlockBreak(playerId, new BlockSource(BlockKey.minecraft("oak_log"), true, false));
        }
    }

    /** One objective of the given type that a zombie kill or an oak log break advances once. */
    private Quest questFor(boolean entityKill) {
        Objective objective = entityKill
                ? new EntityKillObjective(OBJECTIVE_KEY, "Zombies", EnemyKey.minecraft("zombie"), REQUIRED_PROGRESS)
                : new BlockObjective(OBJECTIVE_KEY, "Oak logs", BlockKey.minecraft("oak_log"), REQUIRED_PROGRESS);
        return Quest.builder()
                .id(QUEST_KEY)
                .objectives(List.of(objective))
                .build();
    }

    private Quest deliveryQuest() {
        return Quest.builder()
                .id(QUEST_KEY)
                .objectives(List.of(new DeliveryObjective(
                        OBJECTIVE_KEY, "Deliver items", NpcId.of("test_npc"), "oak_log", REQUIRED_PROGRESS)))
                .build();
    }

    /** Provides two delivery objectives so tests can detect selection of the wrong objective. */
    private Quest twoDeliveryObjectives(ObjectiveKey otherObjectiveKey) {
        return deliveryQuest().toBuilder()
                .objectives(List.of(
                        deliveryQuest().objectives().getFirst(),
                        new DeliveryObjective(otherObjectiveKey, "Other delivery", NpcId.of("test_npc"), "stone",
                                REQUIRED_PROGRESS)))
                .build();
    }

    private void assertPublishedEvents(Class<?>... expectedEventTypes) {
        ArgumentCaptor<DomainEvent> eventCaptor = ArgumentCaptor.forClass(DomainEvent.class);
        verify(eventPublisher, times(expectedEventTypes.length)).publish(eventCaptor.capture());

        List<Class<?>> actualEventTypes = eventCaptor.getAllValues().stream()
                .map(event -> (Class<?>) event.getClass())
                .collect(Collectors.toList());

        assertThat(actualEventTypes)
                .as("progress handling should publish the expected domain events, in order")
                .containsExactlyElementsOf(List.of(expectedEventTypes));
    }
}
