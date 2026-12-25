package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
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
    private final RewardClaimService service = new RewardClaimService(questLogs, this::grant);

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
    class HasUndeliveredRewards {

        @Test
        void isTrueOnlyForTheQuestWithAnOutstandingReward() {
            // Arrange
            results.put(MONEY, RewardDeliveryResult.rejected("refused"));

            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(service.hasUndeliveredRewards(player, QUEST)).isTrue();
            assertThat(service.hasUndeliveredRewards(player, QuestId.of("other"))).isFalse();
        }

        @Test
        void isFalseWhenEverythingWasDelivered() {
            // Act
            service.deliverOpenClaims(player);

            // Assert
            assertThat(service.hasUndeliveredRewards(player, QUEST)).isFalse();
        }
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
