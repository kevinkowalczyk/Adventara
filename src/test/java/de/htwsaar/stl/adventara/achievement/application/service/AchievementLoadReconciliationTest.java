package de.htwsaar.stl.adventara.achievement.application.service;

import de.htwsaar.stl.adventara.skills.application.service.SkillLevelQueryService;
import de.htwsaar.stl.adventara.achievement.infrastructure.listener.AchievementProgressListener;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementSnapshot;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.QuestRequirements;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.SkillRequirements;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import de.htwsaar.stl.adventara.achievement.application.port.AchievementDefinitionSource;
import de.htwsaar.stl.adventara.achievement.application.port.AchievementStateStore;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementEvaluator;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.CompletedQuestCategoriesProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.CompletedQuestsProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.SkillLevelProvider;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;

class AchievementLoadReconciliationTest {
    @Test
    void sourceEventsDuringLoad_ShouldMergeByIdentityWithAnOlderLoadedSnapshot() {
        UUID player = UUID.randomUUID();
        var cache = new AchievementCacheImpl();
        var registry = new AchievementRegistry(Map.of("quests",
                new Achievement("Quests", "Complete three quests", AchievementRank.BRONZE,
                        new QuestRequirements.Completed(3))));
        QuestStatusQuery statuses = mock(QuestStatusQuery.class);
        when(statuses.keysWithStatus(player,
                QuestStatus.COMPLETED)).thenReturn(Set.of("stored", "overlap"));
        var sources
                = new AchievementSourceProgress(List.of(new CompletedQuestsProvider(statuses)));
        var service = new AchievementProgressService(cache, registry, sources, Clock.systemUTC(),
                new PlayerDataCacheImpl(), new GreenrobotDomainEventPublisher(new EventBus()),
                new AchievementEvaluator(registry));

        service.observeSource(player,
                new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                new AchievementTarget.QuestId("overlap")), "overlap", 1);
        service.observeSource(player,
                new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                new AchievementTarget.QuestId("new")), "new", 1);
        service.observeSource(player,
                new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                new AchievementTarget.QuestId("new")), "new", 1);
        cache.replace(player, AchievementSnapshot.empty());
        service.completeLoad(player);

        assertThat(progressOf(cache, registry, sources, player, "quests")).isEqualTo(3);
        assertThat(cache.snapshot(player).unlocks()).containsKey("quests");
        assertThat(cache.snapshot(player).statistics()).isEmpty();
    }
    @Test
    void skillAndCategoryEventsDuringLoad_ShouldNotConstructUnsupportedAggregateKeys() {
        UUID player = UUID.randomUUID();
        var cache = new AchievementCacheImpl();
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
        var sources = new AchievementSourceProgress(List.of(new SkillLevelProvider(new SkillLevelQueryService(skills)),
                new CompletedQuestCategoriesProvider(statuses, mock(QuestCatalogQuery.class))));
        var bus = new EventBus();
        var service = new AchievementProgressService(cache, registry, sources, Clock.systemUTC(),
                new PlayerDataCacheImpl(), new GreenrobotDomainEventPublisher(bus),
                new AchievementEvaluator(registry));
        var catalog = mock(QuestCatalogQuery.class);
        var listener = new AchievementProgressListener(mock(DomainEventSubscriptions.class), service, catalog);
        bus.register(listener);
        bus.post(new LevelUpEvent(player, SkillType.MINING, 9, 10));
        for (String id : List.of("first", "second")) {
            var quest = mock(Quest.class);
            when(quest.id()).thenReturn(id);
            when(quest.questType()).thenReturn(QuestType.FIGHTING);
            when(quest.objectives()).thenReturn(List.of());
            when(catalog.getQuest(id)).thenReturn(Optional.of(quest));
            bus.post(new QuestCompletedEvent(player, id));
        }
        cache.replace(player, AchievementSnapshot.empty());
        service.completeLoad(player);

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

    @Test
    void observeSource_ShouldRejectActionFactsThatCouldBypassPersistentCounters() {
        var cache = new AchievementCacheImpl();
        var registry = new AchievementRegistry(Map.of());
        var service = new AchievementProgressService(cache, registry,
                new AchievementSourceProgress(List.of()), Clock.systemUTC(),
                new PlayerDataCacheImpl(), new GreenrobotDomainEventPublisher(new EventBus()),
                new AchievementEvaluator(registry));
        var actionKey = new AchievementProgressKey(AchievementRequirementType.BLOCK_BROKEN,
                new AchievementTarget.Block(BlockKey.minecraft("stone")));
        assertThatThrownBy(() -> service.observeSource(UUID.randomUUID(), actionKey, "fake", 500))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("recordAction");
    }

    private static int progressOf(AchievementStateStore cache, AchievementDefinitionSource registry,
            AchievementSourceProgress sources, UUID player, String id) {
        var overview = new AchievementOverviewService(cache, registry, sources,
                new AchievementEvaluator(registry));
        return overview.overview(player).entries().stream()
                .filter(entry -> entry.achievementId().equals(id))
                .findFirst().orElseThrow().progress();
    }
}
