package io.github.kevinkowalczyk.adventara.quest.rewards.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.application.service.PlayerDataSaveService;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaim;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaimState;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantReport;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardClaimReleaseService;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardClaimService;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.adapter.RewardClaimSessionEndParticipantAdapter;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.adapter.SavingRewardDeliveryDispatcher;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.listener.RewardsListener;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.QueuedPlayerTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Real quest log, persistence and event bus. A crash is a second {@link Server} on the same database: it
 * only knows what the first one had stored.
 */
class RewardCrashProtectionIntegrationTest {

    private static final QuestId QUEST = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final UUID player = UUID.randomUUID();
    private final List<Reward> handedOut = new ArrayList<>();
    private final List<QuestLog> storedAtHandOut = new ArrayList<>();

    @Nested
    class Completion {

        @Test
        void storesTheCompletionAndTheClaimsBeforeAnythingIsHandedOut() {
            // Arrange
            Server server = new Server();
            server.completeQuest();

            // Act
            server.scheduler.runPlayerTasks();

            // Assert
            assertThat(handedOut).containsExactlyElementsOf(server.rewards());
            assertThat(storedAtHandOut).isNotEmpty().allSatisfy(stored -> {
                assertThat(stored.statusOf(QUEST)).contains(QuestStatus.COMPLETED);
                // Loading turns a claim stored as being in delivery into an uncertain one.
                assertThat(stored.rewardClaims()).extracting(RewardClaim::state)
                        .hasSameSizeAs(server.rewards()).containsOnly(RewardClaimState.UNCERTAIN);
            });
        }
    }

    @Nested
    class Crash {

        @Test
        void afterTheHandOutNeverLeadsToASecondDelivery() {
            // Arrange
            Server crashed = new Server();
            crashed.completeQuest();
            crashed.scheduler.runPlayerTasks();
            int before = handedOut.size();

            // Act
            Server restarted = new Server();
            restarted.login();
            restarted.quests.lifecycle.interact(player, QUEST);
            restarted.scheduler.runPlayerTasks();

            // Assert
            assertThat(handedOut).hasSize(before);
            assertThat(restarted.questLog().statusOf(QUEST)).contains(QuestStatus.COMPLETED);
            assertThat(restarted.questLog().rewardClaims()).isNotEmpty()
                    .allSatisfy(claim -> assertThat(claim.state()).isEqualTo(RewardClaimState.UNCERTAIN));
        }
    }

    @Nested
    class Logout {

        @Test
        void beforeTheHandOutDeliversTheRewardsOnceAtTheNextLogin() {
            // Arrange
            Server server = new Server();
            server.completeQuest();
            server.logout();
            server.scheduler.runPlayerTasks();
            List<Reward> beforeLogin = List.copyOf(handedOut);

            // Act
            server.login();
            server.scheduler.runPlayerTasks();

            // Assert
            assertThat(beforeLogin).isEmpty();
            assertThat(handedOut).containsExactlyElementsOf(server.rewards());
            assertThat(server.questLog().rewardClaims()).isEmpty();
        }

        @Test
        void afterTheHandOutLeavesNothingOutstanding() {
            // Arrange
            Server server = new Server();
            server.completeQuest();
            server.scheduler.runPlayerTasks();

            // Act
            server.logout();
            server.login();
            server.scheduler.runPlayerTasks();

            // Assert
            assertThat(handedOut).containsExactlyElementsOf(server.rewards());
            assertThat(server.questLog().rewardClaims()).isEmpty();
        }
    }

    /** One run of the plugin, whose deliveries wait for {@code scheduler.runPlayerTasks()}. */
    private final class Server {

        private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
        private final QueuedPlayerTaskScheduler scheduler = new QueuedPlayerTaskScheduler();

        private Server() {
            var logs = quests.persistence.questLogCache;
            var dispatcher = new SavingRewardDeliveryDispatcher(
                    new PlayerDataSaveService(quests.persistence.persistence), scheduler);
            var claims = new RewardClaimService(
                    logs, this::grant, dispatcher, new GreenrobotDomainEventPublisher(quests.eventBus));
            new RewardsListener(new GreenrobotDomainEventSubscriptions(quests.eventBus), claims)
                    .registerEventHandlers();
            quests.persistence.sessionEndParticipants.add(
                    new RewardClaimSessionEndParticipantAdapter(new RewardClaimReleaseService(logs)));
        }

        private void completeQuest() {
            login();
            quests.statusAdministration.forceStatus(player, QUEST, QuestStatus.READY);
            // An autosave while the quest is ready: without a newer save, a restart could complete it again.
            quests.persistence.persistence.save(player).join();
            quests.lifecycle.interact(player, QUEST);
        }

        private void login() {
            PlayerLogins.login(quests.logins, player);
        }

        private void logout() {
            quests.persistence.persistence.saveAndRemove(player).join();
        }

        private QuestLog questLog() {
            return quests.persistence.questLogCache.find(player).orElseThrow();
        }

        private List<Reward> rewards() {
            return quests.catalog.getQuest(QUEST).map(Quest::rewards).orElseThrow();
        }

        private RewardGrantReport grant(UUID playerId, List<Reward> requested) {
            var daos = quests.persistence.daos;
            storedAtHandOut.add(QuestLog.restore(
                    daos.questStatuses.getPlayerStatuses(playerId),
                    daos.questProgress.getActiveQuestProgress(playerId),
                    daos.rewardClaims.getClaims(playerId)));
            handedOut.addAll(requested);
            return new RewardGrantReport(List.of(new RewardGrantEntry(
                    0, requested.getFirst(), RewardDeliveryResult.success(), Optional.empty())));
        }
    }
}
