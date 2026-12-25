package io.github.kevinkowalczyk.adventara.quest.infrastructure.claim.database;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaim;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaimState;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class RewardClaimDaoTest {

    private static final QuestId QUEST = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
    private static final Instant EARLIER = Instant.parse("2026-01-02T03:04:05Z");
    private static final Instant LATER = Instant.parse("2026-02-02T03:04:05Z");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final TestDaos daos = new TestDaos(database);
    private final RewardClaimDao dao = daos.rewardClaims;
    private final UUID player = UUID.randomUUID();

    @Nested
    class ReplaceClaims {

        @Test
        void storesEveryFieldAndReturnsTheOldestClaimFirst() {
            // Arrange
            RewardClaim money = claim(new BuiltInReward(RewardType.MONEY, 5), RewardClaimState.UNCERTAIN, LATER);
            RewardClaim bread = claim(new ItemReward("bread", 3), RewardClaimState.OPEN, EARLIER);

            // Act
            dao.replaceClaims(player, List.of(money, bread));

            // Assert
            assertThat(dao.getClaims(player)).containsExactly(bread, money);
        }

        @Test
        void removesClaimsThatAreNoLongerOutstanding() {
            // Arrange
            RewardClaim bread = claim(new ItemReward("bread", 3), RewardClaimState.OPEN, EARLIER);
            RewardClaim money = claim(new BuiltInReward(RewardType.MONEY, 5), RewardClaimState.OPEN, EARLIER);
            dao.replaceClaims(player, List.of(bread, money));

            // Act
            dao.replaceClaims(player, List.of(money));

            // Assert
            assertThat(dao.getClaims(player)).containsExactly(money);
        }

        @Test
        void leavesTheClaimsOfOtherPlayersAlone() {
            // Arrange
            UUID other = UUID.randomUUID();
            RewardClaim bread = claim(new ItemReward("bread", 3), RewardClaimState.OPEN, EARLIER);
            dao.replaceClaims(other, List.of(bread));

            // Act
            dao.replaceClaims(player, List.of());

            // Assert
            assertThat(dao.getClaims(other)).containsExactly(bread);
        }
    }

    @Nested
    class GetClaims {

        @Test
        void returnsNothingForAnUnknownPlayer() {
            // Act & Assert
            assertThat(dao.getClaims(player)).isEmpty();
        }

        @Test
        void keepsClaimsWhenTheQuestDefinitionIsDeleted() {
            // Arrange
            QuestServicesFixture.daoIntegrationQuests(database);
            RewardClaim bread = claim(new ItemReward("bread", 3), RewardClaimState.OPEN, EARLIER);
            dao.replaceClaims(player, List.of(bread));

            // Act
            int deleted = daos.questDefinitions.deleteMissingExcept(Set.of(QuestId.of("another_quest")));

            // Assert
            assertThat(deleted).isPositive();
            assertThat(dao.getClaims(player)).containsExactly(bread);
        }
    }

    private static RewardClaim claim(Reward reward, RewardClaimState state, Instant createdAt) {
        return new RewardClaim(UUID.randomUUID(), QUEST, reward, state, createdAt);
    }
}
