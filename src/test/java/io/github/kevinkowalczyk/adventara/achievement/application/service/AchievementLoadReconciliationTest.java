package io.github.kevinkowalczyk.adventara.achievement.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.skills.application.service.SkillQueryService;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.listener.AchievementProgressListener;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.SkillRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.CompletedQuestCategoriesProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.CompletedQuestsProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement.SkillLevelProvider;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.domain.events.LevelUpEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AchievementLoadReconciliationTest {

    @Nested
    class CompleteLoad {

        @Test
        void mergesSourceEventsByIdentityWithAnOlderLoadedSnapshot() {
            // Arrange
            UUID player = UUID.randomUUID();
            var cache = new AchievementCache(new PlayerDataCache());
            var registry = new AchievementRegistry(Map.of("quests",
                    new Achievement("Quests", "Complete three quests", AchievementRank.BRONZE,
                            new QuestRequirements.Completed(3))));
            QuestStatusQuery statuses = mock(QuestStatusQuery.class);
            when(statuses.keysWithStatus(player,
                    QuestStatus.COMPLETED)).thenReturn(Set.of(QuestId.of("stored"), QuestId.of("overlap")));
            var sources
                    = new AchievementSourceProgress(List.of(new CompletedQuestsProvider(statuses)));
            var service = new AchievementProgressService(cache, registry, sources, Clock.systemUTC(),
                    new GreenrobotDomainEventPublisher(new EventBus()));

            // Act
            service.observeSource(player,
                    new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                    new AchievementTarget.QuestId("overlap")), "overlap", 1);
            service.observeSource(player,
                    new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                    new AchievementTarget.QuestId("new")), "new", 1);
            service.observeSource(player,
                    new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                    new AchievementTarget.QuestId("new")), "new", 1);

            // Arrange
            cache.replace(player, AchievementSnapshot.empty());

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(progressOf(cache, registry, sources, player, "quests")).isEqualTo(3);
            assertThat(cache.snapshot(player).unlocks()).containsKey("quests");
            assertThat(cache.snapshot(player).statistics()).isEmpty();
        }

        @Test
        void skillAndCategoryEventsDuringLoadDoNotConstructUnsupportedAggregateKeys() {
            // Arrange
            UUID player = UUID.randomUUID();
            var cache = new AchievementCache(new PlayerDataCache());
            var skillTarget = new AchievementTarget.Skill(SkillType.MINING);
            var categoryTarget = new AchievementTarget.QuestCategory(QuestType.FIGHTING);
            var registry = new AchievementRegistry(Map.of(
                    "mining", new Achievement("Mining", "Reach level ten", AchievementRank.BRONZE,
                            new SkillRequirements.Level(skillTarget.value(), 10)),
                    "fighting", new Achievement("Fighting", "Complete two quests", AchievementRank.GOLD,
                            new QuestRequirements.InCategory(categoryTarget.value(), 2))));
            var skills = mock(SkillCache.class);
            when(skills.getSkill(player, SkillType.MINING))
                    .thenReturn(Optional.of(new Skill(4, 0, SkillType.MINING)));
            var statuses = mock(QuestStatusQuery.class);
            when(statuses.keysWithStatus(player, QuestStatus.COMPLETED)).thenReturn(Set.of());
            var sources = new AchievementSourceProgress(List.of(new SkillLevelProvider(new SkillQueryService(skills, level -> 0L)),
                    new CompletedQuestCategoriesProvider(statuses, mock(QuestCatalogQuery.class))));
            var bus = new EventBus();
            var service = new AchievementProgressService(cache, registry, sources, Clock.systemUTC(),
                    new GreenrobotDomainEventPublisher(bus));
            var catalog = mock(QuestCatalogQuery.class);
            var listener = new AchievementProgressListener(mock(DomainEventSubscriptions.class), service, catalog);
            bus.register(listener);

            // Act
            bus.post(new LevelUpEvent(player, SkillType.MINING, 9, 10));
            for (QuestId id : List.of(QuestId.of("first"), QuestId.of("second"))) {
                // Arrange
                var quest = mock(Quest.class);
                when(quest.id()).thenReturn(id);
                when(quest.questType()).thenReturn(QuestType.FIGHTING);
                when(quest.objectives()).thenReturn(List.of());
                when(catalog.getQuest(id)).thenReturn(Optional.of(quest));

                // Act
                bus.post(new QuestCompletedEvent(player, id));
            }

            // Arrange
            cache.replace(player, AchievementSnapshot.empty());

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(progressOf(cache, registry, sources, player, "mining")).isEqualTo(10);
            assertThat(progressOf(cache, registry, sources, player, "fighting")).isEqualTo(2);
            assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("mining", "fighting");
            assertThat(cache.snapshot(player).statistics()).isEmpty();
            Set<AchievementProgressKey> observationKeys = cache.withPlayer(
                    player, state -> Set.copyOf(state.observations().keySet()));
            assertThat(observationKeys)
                    .noneMatch(key -> key.target() == AchievementTarget.All.INSTANCE
                            && (key.type() == AchievementRequirementType.SKILL_LEVEL
                                    || key.type()
                                            == AchievementRequirementType.QUEST_CATEGORY_COMPLETED));
            bus.unregister(listener);
        }
    }

    @Nested
    class ObserveSource {

        @Test
        void rejectsActionFactsThatCouldBypassPersistentCounters() {
            // Arrange
            var cache = new AchievementCache(new PlayerDataCache());
            var registry = new AchievementRegistry(Map.of());
            var service = new AchievementProgressService(cache, registry,
                    new AchievementSourceProgress(List.of()), Clock.systemUTC(),
                    new GreenrobotDomainEventPublisher(new EventBus()));
            var actionKey = new AchievementProgressKey(AchievementRequirementType.BLOCK_BROKEN,
                    new AchievementTarget.Block(BlockKey.minecraft("stone")));

            // Act & Assert
            assertThatThrownBy(() -> service.observeSource(UUID.randomUUID(), actionKey, "fake", 500))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("recordAction");
        }
    }

    private static int progressOf(AchievementStateStore cache, AchievementDefinitionSource registry,
            AchievementSourceProgress sources, UUID player, String id) {
        var overview = new AchievementOverviewService(cache, registry, sources);
        return overview.overview(player).entries().stream()
                .filter(entry -> entry.achievementId().equals(id))
                .findFirst().orElseThrow().progress();
    }
}
