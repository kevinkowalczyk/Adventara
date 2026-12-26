package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.reward.RewardDeliveryFinishedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaim;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaimState;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantReport;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.ManualRewardDeliveryDispatcher;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RewardClaimServiceTest {

    private static final QuestId QUEST = QuestId.of("gather_timber");
    private static final Reward BREAD = new ItemReward("bread", 3);
    private static final Reward MONEY = new BuiltInReward(RewardType.MONEY, 5);

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestLogRepository questLogs = new InMemoryQuestLogRepository();
    private final Map<Reward, RewardDeliveryResult> results = new HashMap<>();
    private final Map<Reward, RewardDeliveryResult> fallbacks = new HashMap<>();
    private final List<Reward> attempts = new ArrayList<>();
    private final List<RewardClaimState> statesDuringAttempt = new ArrayList<>();
    private final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();
    private final RewardClaimService service = new RewardClaimService(
            questLogs, this::grant, ManualRewardDeliveryDispatcher.immediate(), events);

    @BeforeEach
    void completeQuest() {
        Quest quest = Quest.builder().id(QUEST).rewards(List.of(BREAD, MONEY)).build();
        questLogs.put(player, QUEST, QuestStatus.READY);
        log().complete(quest, Instant.parse("2026-01-02T03:04:05Z"));
    }

    @Nested
    class DeliverOpenClaims {

        @Test
        void deliversEveryClaimOnceInOrder() {
            // Act
            service.deliverOpenClaims(player);
            service.deliverOpenClaims(player);

            // Assert
            assertThat(attempts).containsExactly(BREAD, MONEY);
            assertThat(log().rewardClaims()).isEmpty();
        }

        @Test
        void marksTheClaimAsInDeliveryBeforeAnythingIsHandedOut() {
            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(statesDuringAttempt).containsExactly(RewardClaimState.DELIVERING, RewardClaimState.DELIVERING);
        }

        static Stream<RewardDeliveryResult> resultsWithoutEffect() {
            return Stream.of(RewardDeliveryResult.rejected("refused"), RewardDeliveryResult.playerUnavailable());
        }

        @ParameterizedTest
        @MethodSource("resultsWithoutEffect")
        void deliversARewardWithoutEffectAgainOnTheNextCall(RewardDeliveryResult withoutEffect) {
            // Arrange
            results.put(MONEY, withoutEffect);
            service.deliverOpenClaims(player);
            List<RewardClaim> afterFirstCall = log().rewardClaims();
            results.remove(MONEY);

            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(afterFirstCall).singleElement().satisfies(claim -> {
                assertThat(claim.reward()).isEqualTo(MONEY);
                assertThat(claim.state()).isEqualTo(RewardClaimState.OPEN);
            });
            assertThat(attempts).containsExactly(BREAD, MONEY, MONEY);
            assertThat(log().rewardClaims()).isEmpty();
        }

        @Test
        void neverRepeatsARewardThatMayHaveBeenDelivered() {
            // Arrange
            results.put(BREAD, RewardDeliveryResult.uncertain("threw"));

            // Act
            service.deliverOpenClaims(player);
            service.deliverOpenClaims(player);

            // Assert
            assertThat(attempts).containsExactly(BREAD, MONEY);
            assertThat(log().rewardClaims()).singleElement()
                    .satisfies(claim -> assertThat(claim.state()).isEqualTo(RewardClaimState.UNCERTAIN));
        }

        @Test
        void treatsAnExceptionAsUncertainAndContinuesWithTheNextClaim() {
            // Arrange
            results.put(BREAD, null);

            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(attempts).containsExactly(BREAD, MONEY);
            assertThat(log().rewardClaims()).singleElement()
                    .satisfies(claim -> assertThat(claim.state()).isEqualTo(RewardClaimState.UNCERTAIN));
        }

        @Test
        void countsGoldNuggetsInsteadOfMoneyAsDelivered() {
            // Arrange
            results.put(MONEY, RewardDeliveryResult.economyUnavailable());
            fallbacks.put(MONEY, RewardDeliveryResult.success());

            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(log().rewardClaims()).isEmpty();
        }

        @Test
        void ignoresAPlayerWithoutLoadedData() {
            // Act
            service.deliverOpenClaims(UUID.randomUUID());

            // Assert
            assertThat(attempts).isEmpty();
        }
    }

    @Nested
    class WaitForTheSave {

        private final ManualRewardDeliveryDispatcher dispatcher = new ManualRewardDeliveryDispatcher();
        private final RewardClaimService waitingService = new RewardClaimService(
                questLogs, RewardClaimServiceTest.this::grant, dispatcher, events);
        private final RewardClaimReleaseService release = new RewardClaimReleaseService(questLogs);

        @Test
        void handsNothingOutBeforeTheClaimsWereSavedAsInDelivery() {
            // Act
            waitingService.deliverOpenClaims(player);

            // Assert
            assertThat(attempts).isEmpty();
            assertThat(log().rewardClaims()).extracting(RewardClaim::state)
                    .containsOnly(RewardClaimState.DELIVERING);
        }

        @Test
        void reopensTheClaimsWhenTheSaveFails() {
            // Arrange
            waitingService.deliverOpenClaims(player);

            // Act
            dispatcher.saveFails();

            // Assert
            assertThat(attempts).isEmpty();
            assertThat(log().rewardClaims()).hasSize(2).extracting(RewardClaim::state)
                    .containsOnly(RewardClaimState.OPEN);
            assertThat(finishedEvents()).containsExactly(false);
        }

        @Test
        void startsNoSecondDeliveryWhileTheFirstOneWaits() {
            // Arrange
            waitingService.deliverOpenClaims(player);

            // Act
            waitingService.deliverOpenClaims(player);

            // Assert
            assertThat(dispatcher.waitingDeliveries()).isEqualTo(1);
        }

        @Test
        void handsNothingOutAfterTheSessionEnded() {
            // Arrange
            waitingService.deliverOpenClaims(player);

            // Act
            release.releaseWaitingClaims(player);
            dispatcher.saveSucceeds();

            // Assert
            assertThat(attempts).isEmpty();
            assertThat(log().rewardClaims()).hasSize(2).extracting(RewardClaim::state)
                    .containsOnly(RewardClaimState.OPEN);
            assertThat(finishedEvents()).isEmpty();
        }

        @Test
        void shutdownReleasesTheClaimsOfEveryLoadedPlayer() {
            // Arrange
            waitingService.deliverOpenClaims(player);

            // Act
            release.releaseAllWaitingClaims();

            // Assert
            assertThat(log().rewardClaims()).hasSize(2).extracting(RewardClaim::state)
                    .containsOnly(RewardClaimState.OPEN);
        }
    }

    @Nested
    class Announce {

        @Test
        void reportsACompleteDeliveryOncePerQuest() {
            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(finishedEvents()).containsExactly(true);
        }

        @Test
        void reportsAnIncompleteDeliveryWhenARewardIsStillOutstanding() {
            // Arrange
            results.put(MONEY, RewardDeliveryResult.rejected("refused"));

            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(finishedEvents()).containsExactly(false);
        }

        @Test
        void staysSilentWithoutOpenClaims() {
            // Arrange
            service.deliverOpenClaims(player);
            events.clear();

            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(finishedEvents()).isEmpty();
        }
    }

    private List<Boolean> finishedEvents() {
        return events.eventsOf(RewardDeliveryFinishedEvent.class).stream()
                .map(RewardDeliveryFinishedEvent::isComplete)
                .toList();
    }

    /** Answers with the prepared result, success by default; a {@code null} result throws. */
    private RewardGrantReport grant(UUID playerId, List<Reward> rewards) {
        Reward reward = rewards.getFirst();
        attempts.add(reward);
        log().rewardClaims().stream()
                .filter(claim -> claim.reward().equals(reward))
                .map(RewardClaim::state)
                .forEach(statesDuringAttempt::add);
        if (results.containsKey(reward) && results.get(reward) == null) {
            throw new IllegalStateException("delivery broke");
        }
        return new RewardGrantReport(List.of(new RewardGrantEntry(0, reward,
                results.getOrDefault(reward, RewardDeliveryResult.success()),
                Optional.ofNullable(fallbacks.get(reward)))));
    }

    private QuestLog log() {
        return questLogs.of(player);
    }
}
