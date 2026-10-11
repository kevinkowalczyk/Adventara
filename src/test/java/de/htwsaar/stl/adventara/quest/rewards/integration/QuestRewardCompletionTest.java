package de.htwsaar.stl.adventara.quest.rewards.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.Reward;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.quest.application.service.QuestStatusWriter;
import de.htwsaar.stl.adventara.quest.infrastructure.lifecycle.QuestLifecycleServiceImpl;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryResult;
import de.htwsaar.stl.adventara.quest.rewards.application.port.InventoryRewardPort;
import de.htwsaar.stl.adventara.quest.rewards.application.service.RewardGrantServiceImpl;
import de.htwsaar.stl.adventara.quest.rewards.infrastructure.listener.RewardsListener;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import java.util.Optional;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestRewardCompletionTest {

    private final UUID player = UUID.randomUUID();
    private final String questId = "reward_order";
    private final List<String> effects = new ArrayList<>();
    private final EventBus eventBus = new EventBus();
    private final QuestStatusQuery statuses = mock(QuestStatusQuery.class);
    private final QuestStatusWriter statusWriter = mock(QuestStatusWriter.class);
    private final QuestCatalogQuery quests = mock(QuestCatalogQuery.class);
    private final CampaignService campaigns = mock(CampaignService.class);
    private final SkillProgressionService skills = mock(SkillProgressionService.class);
    private final QuestProgressService progress = mock(QuestProgressService.class);
    private final RecordingInventory inventory = new RecordingInventory();
    private final RewardGrantServiceImpl rewardService = new RewardGrantServiceImpl(
            inventory, (playerId, amount) -> {
                effects.add("money:" + amount);
                return RewardDeliveryResult.success();
            }, skills);
    private final RewardsListener listener = new RewardsListener(mock(DomainEventSubscriptions.class), rewardService);
    private final QuestLifecycleServiceImpl lifecycle = new QuestLifecycleServiceImpl(mock(DomainEventSubscriptions.class),
            skills, statuses, statusWriter, progress, quests, campaigns,
            new GreenrobotDomainEventPublisher(eventBus));
    private QuestStatus currentStatus = QuestStatus.READY;
    private Quest quest;

    @BeforeEach
    void setUp() {
        quest = new Quest();
        quest.setId(questId);
        Reward bread = new Reward();
        bread.setName(RewardType.BREAD);
        bread.setAmount(3);
        Reward money = new Reward();
        money.setName(RewardType.MONEY);
        money.setAmount(5);
        quest.setRewards(List.of(bread, money));
        when(campaigns.getPlayableQuestNames(player)).thenReturn(Set.of(questId));
        when(quests.getQuest(questId)).thenReturn(Optional.of(quest));
        when(statuses.statusOf(player, questId)).thenAnswer(ignored -> Optional.of(currentStatus));
        doAnswer(invocation -> {
            currentStatus = invocation.getArgument(2);
            effects.add("completed");
            return null;
        }).when(statusWriter).write(player, questId, QuestStatus.COMPLETED);
        when(statuses.keysWithStatus(player, QuestStatus.COMPLETED)).thenAnswer(ignored -> {
            effects.add("unlock");
            return Set.of(questId);
        });
        when(statuses.keysWithStatus(player, QuestStatus.LOCKED)).thenReturn(Set.of());
        when(skills.getSkills(player)).thenReturn(List.of());
        var subscriptions = new GreenrobotDomainEventSubscriptions(eventBus);
        subscriptions.register(listener);
        subscriptions.register(lifecycle);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(listener);
        eventBus.unregister(lifecycle);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void completeQuest_ShouldFinishRewardAttemptsBeforeUnlockingAndNeverRepeat(boolean failItems) {
        // Arrange
        inventory.failItems = failItems;

        // Act
        lifecycle.completeQuest(player, questId);
        lifecycle.completeQuest(player, questId);

        // Assert
        assertThat(currentStatus).isEqualTo(QuestStatus.COMPLETED);
        assertThat(effects).containsExactly("completed", "item:BREAD:3", "money:5", "unlock");
    }

    @Test
    void listener_ShouldStopGrantingAfterUnregistering() {
        // Arrange
        eventBus.unregister(listener);

        // Act
        eventBus.post(new QuestCompletedEvent(player, quest));

        // Assert
        assertThat(effects).isEmpty();
    }

    private class RecordingInventory implements InventoryRewardPort {
        private boolean failItems;

        @Override
        public RewardDeliveryResult checkPlayer(UUID playerId) {
            return RewardDeliveryResult.success();
        }

        @Override
        public RewardDeliveryResult grantItems(UUID playerId, RewardType type, int amount) {
            effects.add("item:" + type + ":" + amount);
            return failItems ? RewardDeliveryResult.failed("Inventory unavailable")
                    : RewardDeliveryResult.success();
        }
    }
}
