package io.github.kevinkowalczyk.adventara.quest.rewards.integration;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardClaimService;
import io.github.kevinkowalczyk.adventara.testsupport.ManualRewardDeliveryDispatcher;
import io.github.kevinkowalczyk.adventara.testsupport.QuestStatusSetup;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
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
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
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
            new RewardsListener(mock(DomainEventSubscriptions.class),
                    new RewardClaimService(statuses, rewardService,
                            ManualRewardDeliveryDispatcher.immediate(), new RecordingDomainEventPublisher()));
    private final GreenrobotDomainEventPublisher publisher = new GreenrobotDomainEventPublisher(eventBus);
    private final QuestLifecycleService lifecycle = new QuestLifecycleService(
            catalog,
            statuses,
            (playerId, completed, npcId) -> {
                effects.add("unlock");
                return new RequirementContext(completed, List.of(), npcId);
            },
            playerId -> Set.of(questId),
            publisher, Clock.systemUTC());

    @BeforeEach
    void setUp() {
        QuestStatusSetup.put(statuses, player, questId, QuestStatus.READY);
        effects.clear();
        new GreenrobotDomainEventSubscriptions(eventBus).register(listener);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(listener);
    }

    @Nested
    class CompleteQuest {

        @Test
        void deliversTheRewardsInOrderAndNeverRepeats() {
            // Act
            lifecycle.interact(player, questId);
            lifecycle.interact(player, questId);

            // Assert
            assertThat(QuestStatusSetup.get(statuses, player, questId)).contains(QuestStatus.COMPLETED);
            assertThat(effects).containsExactly("completed", "item:bread:3", "money:5", "unlock");
        }

        @Test
        void unlocksDependentQuestsAlthoughARewardIsStillOpen() {
            // Arrange
            inventory.rejectItems = true;

            // Act
            lifecycle.interact(player, questId);

            // Assert
            assertThat(QuestStatusSetup.get(statuses, player, questId)).contains(QuestStatus.COMPLETED);
            assertThat(effects).containsExactly("completed", "item:bread:3", "money:5", "unlock");
        }
    }

    @Nested
    class Login {

        @Test
        void deliversOnlyTheRewardThatWasRejectedBefore() {
            // Arrange
            inventory.rejectItems = true;
            lifecycle.interact(player, questId);
            effects.clear();
            inventory.rejectItems = false;

            // Act
            eventBus.post(new PlayerLoadedEvent(player, 1));
            eventBus.post(new PlayerLoadedEvent(player, 2));

            // Assert
            assertThat(effects).containsExactly("item:bread:3");
        }
    }

    @Nested
    class Listener {

        @Test
        void grantsNothingForACompletionWithoutClaims() {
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
            lifecycle.interact(player, questId);

            // Assert
            assertThat(effects).containsExactly("completed", "unlock");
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

    /** Records the moment a quest is stored as completed: when the log is changed, before its events are published. */
    private class RecordingStatusStore implements QuestLogRepository {
        private final InMemoryQuestLogRepository delegate = new InMemoryQuestLogRepository();
        private final Set<QuestId> recordedCompletions = new HashSet<>();

        @Override
        public QuestLog of(UUID playerId) {
            return delegate.of(playerId);
        }

        @Override
        public Optional<QuestLog> find(UUID playerId) {
            return delegate.find(playerId);
        }

        @Override
        public List<QuestLog> loaded() {
            return delegate.loaded();
        }

        @Override
        public void changed(QuestLog log) {
            delegate.changed(log);
            for (QuestId completed : log.questsWithStatus(QuestStatus.COMPLETED)) {
                if (recordedCompletions.add(completed)) {
                    effects.add("completed");
                }
            }
        }
    }

    private class RecordingInventory implements InventoryRewardPort {
        private boolean rejectItems;

        @Override
        public RewardDeliveryResult checkPlayer(UUID playerId) {
            return RewardDeliveryResult.success();
        }

        @Override
        public RewardDeliveryResult grantItems(UUID playerId, RewardItem item, int amount) {
            effects.add("item:" + item.id() + ":" + amount);
            return rejectItems ? RewardDeliveryResult.rejected("Inventory unavailable")
                    : RewardDeliveryResult.success();
        }
    }
}
