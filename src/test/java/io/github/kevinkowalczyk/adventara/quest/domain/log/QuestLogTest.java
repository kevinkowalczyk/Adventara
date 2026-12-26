package io.github.kevinkowalczyk.adventara.quest.domain.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class QuestLogTest {

    private static final Instant COMPLETED_AT = Instant.parse("2026-01-02T03:04:05Z");

    private static final QuestId QUEST = QuestId.of("gather_timber");
    private static final QuestId OTHER = QuestId.of("build_barricade");
    private static final ObjectiveKey OAK = ObjectiveKey.of("oak_logs");
    private static final ObjectiveKey STONE = ObjectiveKey.of("stone");
    private static final int REQUIRED = 3;

    private final UUID player = UUID.randomUUID();

    @Nested
    class Unlock {

        @Test
        void movesLockedQuestToUnlockedAndRecordsStatusThenUnlockedEvent() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);

            // Act
            boolean changed = log.unlock(QUEST);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.UNLOCKED);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(QuestStatusUpdatedEvent.class,
                            updated -> assertThat(updated.getNewStatus()).isEqualTo(QuestStatus.UNLOCKED)),
                    event -> assertThat(event).isInstanceOfSatisfying(QuestUnlockedEvent.class,
                            unlocked -> assertThat(unlocked.getQuestId()).isEqualTo(QUEST)));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"UNLOCKED", "ACTIVE", "READY", "COMPLETED"})
        void ignoresQuestsThatAreNotLocked(QuestStatus status) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            boolean changed = log.unlock(QUEST);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void ignoresUnknownQuest() {
            // Arrange
            QuestLog log = QuestLog.empty(player);

            // Act
            boolean changed = log.unlock(QUEST);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Activate {

        @Test
        void movesUnlockedQuestToActiveAndRecordsStatusThenActivatedEvent() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.UNLOCKED);

            // Act
            boolean changed = log.activate(quest(QUEST));

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOf(QuestStatusUpdatedEvent.class),
                    event -> assertThat(event).isInstanceOfSatisfying(QuestActivatedEvent.class,
                            activated -> assertThat(activated.getQuestId()).isEqualTo(QUEST)));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "ACTIVE", "READY", "COMPLETED"})
        void ignoresQuestsThatAreNotUnlocked(QuestStatus status) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            boolean changed = log.activate(quest(QUEST));

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void createsZeroedProgressForEveryObjectiveOfTheQuest() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.UNLOCKED);

            // Act
            log.activate(twoObjectiveQuest(QUEST));

            // Assert
            assertThat(log.progressOf(QUEST)).containsExactlyInAnyOrderEntriesOf(
                    Map.of(OAK, 0, STONE, 0));
        }

        @Test
        void keepsTheProgressOfTheQuestAfterAFailedActivation() {
            // Arrange
            QuestLog log = activeLog(quest(QUEST));
            log.addDeliveryProgress(quest(QUEST), OAK, 1);

            // Act
            boolean changed = log.activate(quest(QUEST));

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.amountOf(QUEST, OAK)).isEqualTo(1);
        }
    }

    @Nested
    class Counting {

        @Test
        void countsBlockBreaksOfActiveQuests() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);

            // Act
            boolean changed = log.recordBlockBreak(
                    new BlockSource(BlockKey.minecraft("oak_log"), Set.of()), List.of(quest));

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.amountOf(QUEST, OAK)).isEqualTo(1);
            assertThat(eventTypes(log)).containsExactly(ProgressUpdatedEvent.class);
        }

        @Test
        void countsEntityKillsMatchingTheEnemy() {
            // Arrange
            Quest quest = killQuest();
            QuestLog log = activeLog(quest);

            // Act
            boolean changed = log.recordEntityKill(
                    EnemyKey.minecraft("zombie"), new WorldPosition("world", 0, 0), List.of(quest));

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.amountOf(QUEST, ZOMBIES)).isEqualTo(1);
        }

        @Test
        void countsStructureDiscoveriesOfTheMatchingType() {
            // Arrange
            Quest quest = structureQuest();
            QuestLog log = activeLog(quest);

            // Act
            boolean changed = log.recordStructureDiscovery(StructureType.VILLAGE, List.of(quest));

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.amountOf(QUEST, VILLAGE)).isEqualTo(1);
        }

        @Test
        void ignoresRecordingsForQuestsThatAreNotActive() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);

            // Act
            boolean changed = log.recordBlockBreak(
                    new BlockSource(BlockKey.minecraft("oak_log"), Set.of()), List.of(quest));

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.progressOf(QUEST)).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void capsDeliveryAtTheRequiredAmount() {
            // Arrange
            Quest quest = twoObjectiveQuest(QUEST);
            QuestLog log = activeLog(quest);

            // Act
            boolean changed = log.addDeliveryProgress(quest, OAK, REQUIRED + 10);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.amountOf(QUEST, OAK)).isEqualTo(REQUIRED);
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
        }

        @ParameterizedTest
        @CsvSource({"unknown_objective, 1", "oak_logs, 0", "oak_logs, -1"})
        void ignoresUnknownObjectivesAndNonPositiveAmounts(String objectiveKey, int amount) {
            // Arrange
            Quest quest = twoObjectiveQuest(QUEST);
            QuestLog log = activeLog(quest);

            // Act
            boolean changed = log.addDeliveryProgress(quest, ObjectiveKey.of(objectiveKey), amount);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.amountOf(QUEST, OAK)).isZero();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Milestones {

        @Test
        void recordsAMilestoneOnlyWhenItIsFirstReached() {
            // Arrange
            Quest quest = largeQuest();
            QuestLog log = activeLog(quest);

            // Act
            log.addDeliveryProgress(quest, OAK, 4);
            List<DomainEvent> firstPull = log.pullEvents();
            log.addDeliveryProgress(quest, OAK, 1);
            List<DomainEvent> secondPull = log.pullEvents();

            // Assert
            assertThat(firstPull).filteredOn(ObjectiveProgressMilestoneEvent.class::isInstance)
                    .singleElement()
                    .isInstanceOfSatisfying(ObjectiveProgressMilestoneEvent.class, milestone ->
                            assertThat(milestone.getQuestProgressMileStone()).isEqualTo(QuestProgressMileStone.HALF));
            assertThat(secondPull).extracting(Object::getClass).containsExactly(ProgressUpdatedEvent.class);
        }
    }

    @Nested
    class Readiness {

        @Test
        void movesTheActiveQuestToReadyWhenItsLastObjectiveIsDone() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);

            // Act
            boolean changed = log.addDeliveryProgress(quest, OAK, REQUIRED);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.READY);
            assertThat(eventTypes(log)).containsExactly(
                    ObjectiveProgressMilestoneEvent.class,
                    ProgressUpdatedEvent.class,
                    QuestStatusUpdatedEvent.class,
                    QuestReadyEvent.class);
        }

        @Test
        void needsEveryObjectiveDoneBeforeTheQuestIsReady() {
            // Arrange
            Quest quest = twoObjectiveQuest(QUEST);
            QuestLog log = activeLog(quest);

            // Act
            log.addDeliveryProgress(quest, OAK, REQUIRED);

            // Assert
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(log.amountOf(QUEST, OAK)).isEqualTo(REQUIRED);
        }

        @Test
        void dropsTheProgressWhenTheQuestBecomesReady() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);

            // Act
            log.addDeliveryProgress(quest, OAK, REQUIRED);

            // Assert
            assertThat(log.progressOf(QUEST)).isEmpty();
            assertThat(log.amountOf(QUEST, OAK)).isZero();
            assertThat(log.progressSnapshot().quests()).doesNotContainKey(QUEST);
        }
    }

    @Nested
    class ProgressInvariant {

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "UNLOCKED", "READY", "COMPLETED"})
        void hasNoProgressForQuestsThatAreNotActive(QuestStatus status) {
            // Arrange & Act
            QuestLog log = logWith(QUEST, status);

            // Assert
            assertThat(log.progressOf(QUEST)).isEmpty();
            assertThat(log.progressSnapshot().quests()).isEmpty();
        }

        @Test
        void overridingToActiveCreatesZeroedProgress() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);

            // Act
            log.overrideStatus(twoObjectiveQuest(QUEST), QuestStatus.ACTIVE);

            // Assert
            assertThat(log.progressOf(QUEST)).containsExactlyInAnyOrderEntriesOf(Map.of(OAK, 0, STONE, 0));
        }

        @Test
        void overridingToActiveReplacesExistingProgress() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OAK, 2);

            // Act
            log.overrideStatus(quest, QuestStatus.ACTIVE);

            // Assert
            assertThat(log.amountOf(QUEST, OAK)).isZero();
        }

        @Test
        void overridingAwayFromActiveDropsTheProgress() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OAK, 2);

            // Act
            log.overrideStatus(quest, QuestStatus.COMPLETED);

            // Assert
            assertThat(log.progressOf(QUEST)).isEmpty();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.COMPLETED);
        }
    }

    @Nested
    class Queries {

        @Test
        void progressOfReturnsAnImmutableCopy() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OAK, 1);

            // Act
            Map<ObjectiveKey, Integer> progress = log.progressOf(QUEST);

            // Assert
            assertThatThrownBy(() -> progress.put(OAK, REQUIRED))
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThat(log.amountOf(QUEST, OAK)).isEqualTo(1);
        }

        @Test
        void progressSnapshotDoesNotShareTrackersWithTheLog() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);
            PlayerQuestProgress snapshot = log.progressSnapshot();

            // Act
            log.addDeliveryProgress(quest, OAK, 2);
            snapshot.find(QUEST).orElseThrow().increaseProgress(quest.objectives().getFirst(), 1);

            // Assert
            assertThat(snapshot.amountOf(QUEST, OAK)).isEqualTo(1);
            assertThat(log.amountOf(QUEST, OAK)).isEqualTo(2);
        }

        @Test
        void progressSnapshotIsEmptyForAPlayerWithoutActiveQuests() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.UNLOCKED);

            // Act & Assert
            assertThat(log.progressSnapshot().isEmpty()).isTrue();
            assertThat(log.progressSnapshot().player()).isEqualTo(player);
        }
    }

    @Nested
    class InteractionAndAcceptanceQueries {

        @ParameterizedTest
        @CsvSource({
                "LOCKED, ", "UNLOCKED, ACTIVE", "ACTIVE, ", "READY, COMPLETED", "COMPLETED, "
        })
        void interactionTargetFollowsPlayerInteractionRules(QuestStatus status, QuestStatus expected) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            Optional<QuestStatus> target = log.interactionTarget(QUEST);

            // Assert
            assertThat(target).isEqualTo(Optional.ofNullable(expected));
        }

        @ParameterizedTest
        @CsvSource({
                "LOCKED, ACCEPTED", "UNLOCKED, ACCEPTED", "ACTIVE, ALREADY_ACTIVE",
                "READY, ALREADY_READY", "COMPLETED, ALREADY_COMPLETED"
        })
        void acceptanceReportsTheStartedStateOfTheQuest(QuestStatus status, AcceptanceResult expected) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            AcceptanceResult result = log.acceptance(QUEST);

            // Assert
            assertThat(result).isEqualTo(expected);
        }

        @Test
        void acceptanceReportsUnknownQuest() {
            // Arrange
            QuestLog log = QuestLog.empty(player);

            // Act
            AcceptanceResult result = log.acceptance(QUEST);

            // Assert
            assertThat(result).isEqualTo(AcceptanceResult.QUEST_NOT_FOUND);
        }
    }

    @Nested
    class Complete {

        @Test
        void movesReadyQuestToCompletedAndRecordsStatusThenCompletedEvent() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.READY);

            // Act
            boolean changed = log.complete(quest(QUEST), COMPLETED_AT);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOf(QuestStatusUpdatedEvent.class),
                    event -> assertThat(event).isInstanceOfSatisfying(QuestCompletedEvent.class,
                            completed -> assertThat(completed.getQuestId()).isEqualTo(QUEST)));
        }

        @ParameterizedTest
        @EnumSource(value = QuestStatus.class, names = {"LOCKED", "UNLOCKED", "ACTIVE", "COMPLETED"})
        void ignoresQuestsThatAreNotReady(QuestStatus status) {
            // Arrange
            QuestLog log = logWith(QUEST, status);

            // Act
            boolean changed = log.complete(quest(QUEST), COMPLETED_AT);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(QUEST)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class AddMissing {

        @Test
        void addsUnknownQuestsAsLockedWithoutEvents() {
            // Arrange
            QuestLog log = QuestLog.empty(player);

            // Act
            List<QuestId> added = log.addMissing(List.of(QUEST, OTHER));

            // Assert
            assertThat(added).containsExactly(QUEST, OTHER);
            assertThat(log.questsWithStatus(QuestStatus.LOCKED)).containsExactlyInAnyOrder(QUEST, OTHER);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void addsEachQuestOnceWhenTheInputRepeatsIt() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.ACTIVE);

            // Act
            List<QuestId> added = log.addMissing(List.of(QUEST, OTHER, OTHER));

            // Assert
            assertThat(added).containsExactly(OTHER);
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
        }
    }

    @Nested
    class OverrideStatus {

        @Test
        void setsAnyStatusAndRecordsOnlyTheStatusUpdate() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);

            // Act
            log.overrideStatus(quest(QUEST), QuestStatus.COMPLETED);

            // Assert
            assertThat(log.statusOf(QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(log.pullEvents()).singleElement().isInstanceOfSatisfying(QuestStatusUpdatedEvent.class,
                    updated -> assertThat(updated.getNewStatus()).isEqualTo(QuestStatus.COMPLETED));
        }

        @Test
        void recordsAnUpdateEvenWhenTheStatusDoesNotChange() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.COMPLETED);

            // Act
            log.overrideStatus(quest(QUEST), QuestStatus.COMPLETED);

            // Assert
            assertThat(log.pullEvents()).singleElement().isInstanceOf(QuestStatusUpdatedEvent.class);
        }
    }

    @Nested
    class PullEvents {

        @Test
        void returnsEventsInRecordingOrderAndClearsThem() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.UNLOCKED);
            log.activate(quest(QUEST));
            log.overrideStatus(quest(OTHER), QuestStatus.LOCKED);

            // Act
            List<DomainEvent> first = log.pullEvents();
            List<DomainEvent> second = log.pullEvents();

            // Assert
            assertThat(first).extracting(Object::getClass).containsExactly(
                    QuestStatusUpdatedEvent.class, QuestActivatedEvent.class, QuestStatusUpdatedEvent.class);
            assertThat(second).isEmpty();
        }

        @Test
        void keepsFailedTransitionsOutOfTheQueue() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.LOCKED);
            log.activate(quest(QUEST));

            // Act
            log.complete(quest(QUEST), COMPLETED_AT);

            // Assert
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class RewardClaims {

        private static final Reward BREAD = new ItemReward("bread", 3);
        private static final Reward MONEY = new BuiltInReward(RewardType.MONEY, 5);

        private final Quest rewarded = Quest.builder().id(QUEST).rewards(List.of(BREAD, MONEY)).build();

        @Test
        void completionCreatesOneOpenClaimPerRewardInOrder() {
            // Act
            QuestLog log = completedLog();

            // Assert
            assertThat(log.rewardClaims()).extracting(RewardClaim::reward).containsExactly(BREAD, MONEY);
            assertThat(log.rewardClaims()).allSatisfy(claim -> {
                assertThat(claim.questId()).isEqualTo(QUEST);
                assertThat(claim.state()).isEqualTo(RewardClaimState.OPEN);
                assertThat(claim.createdAt()).isEqualTo(COMPLETED_AT);
            });
        }

        @Test
        void refusedCompletionCreatesNoClaims() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.ACTIVE);

            // Act
            log.complete(rewarded, COMPLETED_AT);

            // Assert
            assertThat(log.rewardClaims()).isEmpty();
        }

        @Test
        void deliveredClaimIsRemoved() {
            // Arrange
            QuestLog log = completedLog();
            UUID bread = log.rewardClaims().getFirst().id();
            log.beginDelivery(bread);

            // Act
            boolean changed = log.delivered(bread);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.rewardClaims()).extracting(RewardClaim::reward).containsExactly(MONEY);
        }

        @Test
        void reopenedClaimCanBeDeliveredAgain() {
            // Arrange
            QuestLog log = completedLog();
            UUID bread = log.rewardClaims().getFirst().id();
            log.beginDelivery(bread);

            // Act
            boolean reopened = log.reopen(bread);

            // Assert
            assertThat(reopened).isTrue();
            assertThat(log.beginDelivery(bread)).isTrue();
        }

        @Test
        void uncertainClaimIsNeverDeliveredAgain() {
            // Arrange
            QuestLog log = completedLog();
            UUID bread = log.rewardClaims().getFirst().id();
            log.beginDelivery(bread);

            // Act
            boolean marked = log.markUncertain(bread);

            // Assert
            assertThat(marked).isTrue();
            assertThat(log.beginDelivery(bread)).isFalse();
            assertThat(log.reopen(bread)).isFalse();
            assertThat(log.delivered(bread)).isFalse();
            assertThat(log.rewardClaims().getFirst().state()).isEqualTo(RewardClaimState.UNCERTAIN);
        }

        @Test
        void outcomesNeedAStartedDelivery() {
            // Arrange
            QuestLog log = completedLog();
            UUID bread = log.rewardClaims().getFirst().id();

            // Act & Assert
            assertThat(log.delivered(bread)).isFalse();
            assertThat(log.reopen(bread)).isFalse();
            assertThat(log.markUncertain(bread)).isFalse();
            assertThat(log.beginDelivery(UUID.randomUUID())).isFalse();
            assertThat(log.rewardClaims()).hasSize(2);
        }

        @Test
        void endingTheSessionReopensOnlyClaimsWhoseHandOutHasNotStarted() {
            // Arrange
            QuestLog log = completedLog();
            UUID bread = log.rewardClaims().getFirst().id();
            UUID money = log.rewardClaims().getLast().id();
            log.beginDelivery(bread);
            log.beginDelivery(money);
            log.beginHandOut(bread);

            // Act
            boolean reopened = log.reopenWaiting();

            // Assert
            assertThat(reopened).isTrue();
            assertThat(log.rewardClaims()).extracting(RewardClaim::state)
                    .containsExactly(RewardClaimState.DELIVERING, RewardClaimState.OPEN);
            assertThat(log.reopenWaiting()).isFalse();
        }

        @Test
        void handOutStartsOnceAndOnlyForAClaimInDelivery() {
            // Arrange
            QuestLog log = completedLog();
            UUID bread = log.rewardClaims().getFirst().id();

            // Act
            boolean whileOpen = log.beginHandOut(bread);
            log.beginDelivery(bread);
            boolean first = log.beginHandOut(bread);
            boolean second = log.beginHandOut(bread);

            // Assert
            assertThat(whileOpen).isFalse();
            assertThat(first).isTrue();
            assertThat(second).isFalse();
        }

        @Test
        void reopenedClaimCanBeHandedOutInALaterDelivery() {
            // Arrange
            QuestLog log = completedLog();
            UUID bread = log.rewardClaims().getFirst().id();
            log.beginDelivery(bread);
            log.beginHandOut(bread);
            log.reopen(bread);

            // Act
            log.beginDelivery(bread);

            // Assert
            assertThat(log.beginHandOut(bread)).isTrue();
        }

        @Test
        void restoreMakesInterruptedDeliveriesUncertainAndKeepsOpenClaims() {
            // Arrange
            QuestLog log = completedLog();
            log.beginDelivery(log.rewardClaims().getFirst().id());
            QuestLogSnapshot saved = log.persistenceSnapshot();

            // Act
            QuestLog restored = QuestLog.restore(saved.statuses(), saved.progress(), saved.rewardClaims());

            // Assert
            assertThat(restored.rewardClaims()).extracting(RewardClaim::state)
                    .containsExactly(RewardClaimState.UNCERTAIN, RewardClaimState.OPEN);
        }

        @Test
        void completingAgainAfterAnAdministratorResetAddsNewClaims() {
            // Arrange
            QuestLog log = completedLog();
            log.overrideStatus(rewarded, QuestStatus.READY);

            // Act
            log.complete(rewarded, COMPLETED_AT);

            // Assert
            assertThat(log.rewardClaims()).extracting(RewardClaim::reward)
                    .containsExactly(BREAD, MONEY, BREAD, MONEY);
        }

        private QuestLog completedLog() {
            QuestLog log = logWith(QUEST, QuestStatus.READY);
            log.complete(rewarded, COMPLETED_AT);
            return log;
        }
    }

    @Nested
    class Snapshot {

        @Test
        void copiesTheStatusesOfThePlayer() {
            // Arrange
            QuestLog log = logWith(QUEST, QuestStatus.ACTIVE);

            // Act
            PlayerQuestStatuses snapshot = log.snapshot();
            log.overrideStatus(quest(QUEST), QuestStatus.READY);

            // Assert
            assertThat(snapshot.player()).isEqualTo(player);
            assertThat(snapshot.statusOf(QUEST)).contains(QuestStatus.ACTIVE);
        }

        @Test
        void persistenceSnapshotTakesStatusesAndProgressTogether() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OAK, 2);

            // Act
            QuestLogSnapshot snapshot = log.persistenceSnapshot();

            // Assert
            assertThat(snapshot.statuses().statusOf(QUEST)).contains(QuestStatus.ACTIVE);
            assertThat(snapshot.progress().amountOf(QUEST, OAK)).isEqualTo(2);
        }

        @Test
        void restoresTheStatusesWithoutPendingEvents() {
            // Arrange
            PlayerQuestStatuses saved = new PlayerQuestStatuses(player,
                    Map.of(QUEST, QuestStatus.READY, OTHER, QuestStatus.LOCKED));

            // Act
            QuestLog restored = QuestLog.restore(saved, PlayerQuestProgress.empty(player), List.of());

            // Assert
            assertThat(restored.player()).isEqualTo(player);
            assertThat(restored.snapshot()).isEqualTo(saved);
            assertThat(restored.questsWithStatus(QuestStatus.LOCKED)).isEqualTo(Set.of(OTHER));
            assertThat(restored.pullEvents()).isEmpty();
        }

        @Test
        void roundTripKeepsEveryStatusAndProgress() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestLog log = activeLog(quest);
            log.addDeliveryProgress(quest, OAK, 2);
            log.addMissing(List.of(OTHER));

            // Act
            QuestLogSnapshot saved = log.persistenceSnapshot();
            QuestLog restored = QuestLog.restore(saved.statuses(), saved.progress(), saved.rewardClaims());

            // Assert
            assertThat(restored.snapshot()).isEqualTo(log.snapshot());
            assertThat(restored.progressSnapshot().amountsOf(QUEST)).isEqualTo(log.progressOf(QUEST));
        }

        @Test
        void dropsProgressOfQuestsThatAreNotActive() {
            // Arrange
            PlayerQuestStatuses statuses = new PlayerQuestStatuses(player,
                    Map.of(QUEST, QuestStatus.READY, OTHER, QuestStatus.ACTIVE));
            PlayerQuestProgress stored = new PlayerQuestProgress(player, Map.of(
                    QUEST, progressWith(OAK, 2),
                    OTHER, progressWith(OAK, 1)));

            // Act
            QuestLog restored = QuestLog.restore(statuses, stored, List.of());

            // Assert
            assertThat(restored.progressSnapshot().quests()).containsOnlyKeys(OTHER);
            assertThat(restored.amountOf(OTHER, OAK)).isEqualTo(1);
            assertThat(restored.amountOf(QUEST, OAK)).isZero();
        }

        @Test
        void startsAnActiveQuestWithoutStoredProgressFromZero() {
            // Arrange
            PlayerQuestStatuses statuses = new PlayerQuestStatuses(player, Map.of(QUEST, QuestStatus.ACTIVE));

            // Act
            QuestLog restored = QuestLog.restore(statuses, PlayerQuestProgress.empty(player), List.of());

            // Assert
            assertThat(restored.progressSnapshot().quests()).containsOnlyKeys(QUEST);
            assertThat(restored.amountOf(QUEST, OAK)).isZero();
        }

        @Test
        void copiesTheStoredProgressSoLaterChangesDoNotReachTheLog() {
            // Arrange
            Quest quest = quest(QUEST);
            QuestProgress stored = progressWith(OAK, 1);
            QuestLog restored = QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(QUEST, QuestStatus.ACTIVE)),
                    new PlayerQuestProgress(player, Map.of(QUEST, stored)), List.of());

            // Act
            stored.increaseProgress(quest.objectives().getFirst(), 1);

            // Assert
            assertThat(restored.amountOf(QUEST, OAK)).isEqualTo(1);
        }

        @Test
        void rejectsProgressOfAnotherPlayer() {
            // Arrange
            PlayerQuestStatuses statuses = new PlayerQuestStatuses(player, Map.of());

            // Act & Assert
            assertThatThrownBy(() -> QuestLog.restore(statuses, PlayerQuestProgress.empty(UUID.randomUUID()), List.of()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    private static List<Class<?>> eventTypes(QuestLog log) {
        return log.pullEvents().stream().<Class<?>>map(DomainEvent::getClass).toList();
    }

    private static final ObjectiveKey ZOMBIES = ObjectiveKey.of("zombies");
    private static final ObjectiveKey VILLAGE = ObjectiveKey.of("village");

    private static Objective block(ObjectiveKey key, String blockName, int amount) {
        return new BlockObjective(key, key.value(), BlockKey.minecraft(blockName), amount);
    }

    private static Quest quest(QuestId questId) {
        return Quest.builder()
                .id(questId)
                .objectives(List.of(block(OAK, "oak_log", REQUIRED)))
                .build();
    }

    private static Quest largeQuest() {
        return Quest.builder()
                .id(QUEST)
                .objectives(List.of(block(OAK, "oak_log", 8)))
                .build();
    }

    private static Quest twoObjectiveQuest(QuestId questId) {
        return Quest.builder()
                .id(questId)
                .objectives(List.of(block(OAK, "oak_log", REQUIRED), block(STONE, "stone", 5)))
                .build();
    }

    private static Quest killQuest() {
        return Quest.builder()
                .id(QUEST)
                .objectives(List.of(new EntityKillObjective(ZOMBIES, "Zombies",
                        EnemyKey.minecraft("zombie"), 2)))
                .build();
    }

    private static Quest structureQuest() {
        return Quest.builder()
                .id(QUEST)
                .objectives(List.of(new StructureObjective(VILLAGE, "Village", StructureType.VILLAGE, 2)))
                .build();
    }

    private static QuestProgress progressWith(ObjectiveKey key, int amount) {
        return new QuestProgress(new HashMap<>(Map.of(key, amount)), new HashMap<>());
    }

    private QuestLog activeLog(Quest quest) {
        QuestLog log = QuestLog.empty(player);
        log.overrideStatus(quest, QuestStatus.ACTIVE);
        log.pullEvents();
        return log;
    }

    private QuestLog logWith(QuestId questId, QuestStatus status) {
        QuestLog log = QuestLog.empty(player);
        log.overrideStatus(quest(questId), status);
        log.pullEvents();
        return log;
    }
}
