package io.github.kevinkowalczyk.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.gameplay.application.service.GameplayProgressService;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.ItemCraftedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestProgressListener;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache.QuestLogCache;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.adapter.SkillActionExperienceAdapter;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import io.github.kevinkowalczyk.adventara.skills.domain.reward.VanillaBlockSkillRewards;
import io.github.kevinkowalczyk.adventara.skills.domain.reward.VanillaEnemySkillRewards;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class QuestSourceProgressIntegrationTest {

    private static final QuestId QUEST_ID = QuestId.of("source_targets");
    private final UUID player = UUID.randomUUID();
    private final EventBus eventBus = new EventBus();
    private final SkillExperienceRecorder skills = mock(SkillExperienceRecorder.class);
    private final GameplayProgressService gameplay = new GameplayProgressService(
            eventBus::post,
            new SkillActionExperienceAdapter(
                    new VanillaBlockSkillRewards()::resolve, new VanillaEnemySkillRewards()::resolve, skills));
    private final PlayerDataCache playerDataCache = mock(PlayerDataCache.class);
    private final QuestCatalogQuery questService = mock(QuestCatalogQuery.class);
    private final QuestLogCache cache = new QuestLogCache(playerDataCache);
    private final QuestProgressService progressService = new QuestProgressService(
            cache, questService,
            new GreenrobotDomainEventPublisher(eventBus));
    private final QuestProgressListener progressListener =
            new QuestProgressListener(mock(DomainEventSubscriptions.class), progressService);
    private final CollectedEvents events = new CollectedEvents();

    @BeforeEach
    void setUp() {
        eventBus.register(progressListener);
        eventBus.register(events);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(progressListener);
        eventBus.unregister(events);
    }

    @Nested
    class BlockBreak {

        @Test
        void advancesExactAndGroupOnceAndPublishesOneReadyTransition() {
            // Arrange
            BlockSource oak = new BlockSource(BlockKey.minecraft("oak_log"), true, false);
            prepareQuest(List.of(
                    new BlockObjective(ObjectiveKey.of("exact"), "Oak", oak.key(), 1),
                    new BlockTagObjective(ObjectiveKey.of("group"), "Wood", new BlockTagKey("minecraft:logs"), 1)));
            BlockBrokenEvent event = new BlockBrokenEvent(player, oak);

            // Act
            eventBus.post(event);
            eventBus.post(event);

            // Assert
            assertThat(cache.find(player).orElseThrow().statusOf(QUEST_ID)).contains(QuestStatus.READY);
            assertThat(progressService.progressOf(player, QUEST_ID))
                    .as("a quest that became ready drops its progress")
                    .isEmpty();
            assertThat(events.updates).hasSize(1);
            assertThat(events.ready).hasSize(1);
            verify(playerDataCache).markDirty(player);
        }
    }

    @Nested
    class GameplayRecording {

        @Test
        void advancesAnySupportedExactTarget() {
            // Arrange
            BlockSource glass = new BlockSource(BlockKey.minecraft("glass"), false, false);
            EnemyKey bat = EnemyKey.minecraft("bat");
            prepareQuest(List.of(
                    new BlockObjective(ObjectiveKey.of("glass"), "Glass", glass.key(), 2),
                    new EntityKillObjective(ObjectiveKey.of("bat"), "Bat", bat, 2, Optional.empty())));

            // Act
            gameplay.recordBlockBreak(player, glass);
            gameplay.recordEntityKill(player, bat, new WorldPosition("world", 1, 2));

            // Assert
            assertThat(progressService.progressOf(player, QUEST_ID))
                    .containsEntry(ObjectiveKey.of("glass"), 1).containsEntry(ObjectiveKey.of("bat"), 1);
            assertThat(events.updates).hasSize(2);
            assertThat(events.ready).isEmpty();
            verifyNoInteractions(skills);
        }
    }

    @Nested
    class EntityKill {

        @Test
        void usesTheDeathAreaAndPublishesNothingForAWrongWorld() {
            // Arrange
            EnemyKey zombie = EnemyKey.minecraft("zombie");
            prepareQuest(List.of(new EntityKillObjective(ObjectiveKey.of("zombie"), "Zombie", zombie, 2,
                    Optional.of(new QuestArea("world", 0, 0, 5)))));

            // Act
            eventBus.post(new EntityKillEvent(player, EnemyKey.minecraft("zombie"),
                    new WorldPosition("nether", 0, 0)));
            eventBus.post(new EntityKillEvent(player, EnemyKey.minecraft("zombie"),
                    new WorldPosition("world", 3, 4)));

            // Assert
            assertThat(progressService.currentProgress(player, QUEST_ID, ObjectiveKey.of("zombie"))).isEqualTo(1);
            assertThat(events.updates).hasSize(1);
            verify(playerDataCache).markDirty(player);
        }
    }

    @Nested
    class MixedEvents {

        @Test
        void advancesTagsAndExactTargetsTogether() {
            // Arrange
            prepareQuest(List.of(
                    new BlockObjective(ObjectiveKey.of("exact"), "Oak", BlockKey.minecraft("oak_log"), 2),
                    new BlockTagObjective(ObjectiveKey.of("wood"), "Wood", new BlockTagKey("minecraft:logs"), 2),
                    new EntityKillObjective(ObjectiveKey.of("goblin"), "Goblin", EnemyKey.minecraft("zombie"), 2)));

            // Act
            eventBus.post(new BlockBrokenEvent(player, new BlockSource(BlockKey.minecraft("oak_log"), true, false)));
            eventBus.post(new EntityKillEvent(player, EnemyKey.minecraft("zombie"),
                    new WorldPosition("world", 0, 0)));

            // Assert
            assertThat(progressService.progressOf(player, QUEST_ID))
                    .containsEntry(ObjectiveKey.of("exact"), 1).containsEntry(ObjectiveKey.of("wood"), 1).containsEntry(ObjectiveKey.of("goblin"), 1);
            assertThat(events.updates).hasSize(2);
        }

        @Test
        void recordsCraftedItemsAcrossPartialBatchesWithoutAwardingSkillXp() {
            // Arrange
            ItemKey pickaxe = new ItemKey("minecraft:iron_pickaxe");
            prepareQuest(List.of(new CraftItemObjective(
                    ObjectiveKey.of("pickaxes"), "Craft pickaxes", pickaxe, 3)));

            // Act
            gameplay.recordItemCraft(player, new ItemKey("minecraft:oak_planks"), 4);
            gameplay.recordItemCraft(player, pickaxe, 2);

            // Assert
            assertThat(progressService.progressOf(player, QUEST_ID))
                    .containsEntry(ObjectiveKey.of("pickaxes"), 2);

            // Act
            eventBus.post(new ItemCraftedEvent(player, pickaxe, 2));

            // Assert
            assertThat(cache.of(player).snapshot().statusOf(QUEST_ID)).contains(QuestStatus.READY);
            assertThat(events.updates).hasSize(2);
            assertThat(events.ready).hasSize(1);
            verifyNoInteractions(skills);
        }
    }

    /** Initializes real cached counters while replacing only the external quest lookup. */
    private void prepareQuest(List<Objective> objectives) {
        Quest quest = Quest.builder()
                .id(QUEST_ID)
                .objectives(objectives)
                .build();
        when(questService.getQuest(QUEST_ID)).thenReturn(Optional.of(quest));
        QuestLog log = cache.of(player);
        log.overrideStatus(quest, QuestStatus.ACTIVE);
        log.pullEvents();
        clearInvocations(playerDataCache);
    }

    public static final class CollectedEvents {
        private final List<ProgressUpdatedEvent> updates = new ArrayList<>();
        private final List<QuestReadyEvent> ready = new ArrayList<>();

        @Subscribe
        public void onProgress(ProgressUpdatedEvent event) {
            updates.add(event);
        }

        @Subscribe
        public void onReady(QuestReadyEvent event) {
            ready.add(event);
        }
    }
}
