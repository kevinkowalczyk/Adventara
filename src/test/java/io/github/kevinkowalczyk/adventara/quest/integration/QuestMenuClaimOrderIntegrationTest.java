package io.github.kevinkowalczyk.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardClaimService;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestMenuActions;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.QuestTrackerService;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantReport;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardGrantUseCase;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.listener.RewardsListener;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Claiming through the quest menu grants rewards before dependent quests unlock, on the real bus. */
class QuestMenuClaimOrderIntegrationTest {

    private static final QuestId TIMBER = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
    private static final QuestId SUPPLIES = QuestDefinitionFixtures.DELIVER_BARRICADE_SUPPLIES_QUEST_ID;
    private static final int REQUIRED_LOGS = 12;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
    private final UUID playerId = UUID.randomUUID();
    private final Player player = mock(Player.class);
    private final List<Optional<QuestStatus>> dependentStatusAtGrant = new ArrayList<>();
    private RewardClaimService claims;

    @BeforeEach
    void setUp() {
        when(player.getUniqueId()).thenReturn(playerId);
        PlayerLogins.login(quests.logins, playerId);
        RewardGrantUseCase rewards = mock(RewardGrantUseCase.class);
        when(rewards.grantRewards(any(), any())).thenAnswer(invocation -> {
            dependentStatusAtGrant.add(quests.statusQuery.statusOf(playerId, SUPPLIES));
            Reward reward = invocation.<List<Reward>>getArgument(1).getFirst();
            return new RewardGrantReport(List.of(
                    new RewardGrantEntry(0, reward, RewardDeliveryResult.success(), Optional.empty())));
        });
        claims = new RewardClaimService(quests.persistence.questLogCache, rewards);
        new RewardsListener(new GreenrobotDomainEventSubscriptions(quests.eventBus), claims)
                .registerEventHandlers();
    }

    @Test
    void grantsTheRewardsWhileTheDependentQuestIsStillLocked() {
        // Arrange
        quests.lifecycle.interactAtNpc(playerId, TIMBER, NpcId.of("miner"));
        for (int i = 0; i < REQUIRED_LOGS; i++) {
            quests.eventBus.post(new BlockBrokenEvent(
                    playerId, new BlockSource(BlockKey.minecraft("oak_log"), true, false)));
        }
        QuestMenuActions actions = new QuestMenuActions(
                quests.lifecycle,
                mock(QuestTrackerService.class),
                quests.statusQuery,
                quests.catalog,
                claims,
                mock(MenuFeedback.class));

        // Act
        actions.interact(player, TIMBER, () -> { });

        // Assert
        assertThat(dependentStatusAtGrant).isNotEmpty().containsOnly(Optional.of(QuestStatus.LOCKED));
        assertThat(quests.statusQuery.statusOf(playerId, SUPPLIES)).contains(QuestStatus.UNLOCKED);
    }
}
