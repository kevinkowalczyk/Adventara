package io.github.kevinkowalczyk.adventara.quest.rewards.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.delivery.domain.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusWriter;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.InventoryRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardGrantService;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.listener.RewardsListener;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestStatusStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestRewardCompletionTest {

    private final UUID player = UUID.randomUUID();
    private final QuestId questId = QuestId.of("reward_order");
    private final List<String> effects = new ArrayList<>();
    private final EventBus eventBus = new EventBus();
    private final Quest quest = rewardQuest();
    private final RecordingStatusStore statuses = new RecordingStatusStore();
    private final SkillExperienceRecorder skills = mock(SkillExperienceRecorder.class);
    private final RecordingInventory inventory = new RecordingInventory();
    private final RewardGrantService rewardService = new RewardGrantService(
            inventory, (playerId, amount) -> {
                effects.add("money:" + amount);
                return RewardDeliveryResult.success();
            }, skills, () -> Map.of("bread", RewardItem.plain("bread", new ItemKey("minecraft:bread"))));
    private final QuestCatalogService catalog = InMemoryQuestDefinitions.catalogOf(List.of(quest));
    private final RewardsListener listener =
            new RewardsListener(mock(DomainEventSubscriptions.class), rewardService, catalog);
    private final GreenrobotDomainEventPublisher publisher = new GreenrobotDomainEventPublisher(eventBus);
    private final QuestLifecycleService lifecycle = new QuestLifecycleService(
            catalog,
            statuses,
            new QuestStatusWriter(statuses, publisher),
            mock(QuestProgressService.class),
            (playerId, completed, npcId) -> {
                effects.add("unlock");
                return new RequirementContext(completed, List.of(), npcId);
            },
            playerId -> Set.of(questId),
            publisher);

    @BeforeEach
    void setUp() {
        statuses.put(player, questId, QuestStatus.READY);
        effects.clear();
        new GreenrobotDomainEventSubscriptions(eventBus).register(listener);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(listener);
    }

    @Nested
    class CompleteQuest {

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void finishesRewardAttemptsBeforeUnlockingAndNeverRepeats(boolean failItems) {
            // Arrange
            inventory.failItems = failItems;

            // Act
            lifecycle.interact(player, questId);
            lifecycle.interact(player, questId);

            // Assert
            assertThat(statuses.get(player, questId)).contains(QuestStatus.COMPLETED);
            assertThat(effects).containsExactly("completed", "item:bread:3", "money:5", "unlock");
        }
    }

    @Nested
    class Listener {

        @Test
        void grantsNothingForQuestWithoutLoadedDefinition() {
            // Act
            eventBus.post(new QuestCompletedEvent(player, QuestId.of("removed_quest")));

            // Assert
            assertThat(effects).isEmpty();
        }

        @Test
        void stopsGrantingAfterUnregistering() {
            // Arrange
            eventBus.unregister(listener);

            // Act
            eventBus.post(new QuestCompletedEvent(player, questId));

            // Assert
            assertThat(effects).isEmpty();
        }
    }

    private Quest rewardQuest() {
        Reward bread = new ItemReward("bread", 3);
        Reward money = new BuiltInReward(RewardType.MONEY, 5);
        return Quest.builder()
                .id(questId)
                .rewards(List.of(bread, money))
                .build();
    }

    /** Records the moment a quest is stored as completed. */
    private class RecordingStatusStore implements QuestStatusStore {
        private final InMemoryQuestStatusStore delegate = new InMemoryQuestStatusStore();

        @Override
        public Optional<QuestStatus> get(UUID playerId, QuestId questId) {
            return delegate.get(playerId, questId);
        }

        @Override
        public PlayerQuestStatuses getAll(UUID playerId) {
            return delegate.getAll(playerId);
        }

        @Override
        public void put(UUID playerId, QuestId questId, QuestStatus status) {
            delegate.put(playerId, questId, status);
            if (status == QuestStatus.COMPLETED) {
                effects.add("completed");
            }
        }
    }

    private class RecordingInventory implements InventoryRewardPort {
        private boolean failItems;

        @Override
        public RewardDeliveryResult checkPlayer(UUID playerId) {
            return RewardDeliveryResult.success();
        }

        @Override
        public RewardDeliveryResult grantItems(UUID playerId, RewardItem item, int amount) {
            effects.add("item:" + item.id() + ":" + amount);
            return failItems ? RewardDeliveryResult.failed("Inventory unavailable")
                    : RewardDeliveryResult.success();
        }
    }
}
