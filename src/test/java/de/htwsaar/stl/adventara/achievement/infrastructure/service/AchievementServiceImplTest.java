package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementUnlockedEvent;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementSnapshot;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.QuestRequirements;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.SkillRequirements;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.evaluation.AchievementEvaluator;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.AchievementRequirementService;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

class AchievementServiceImplTest {
    private final UUID player = UUID.randomUUID();
    private final Instant time = Instant.parse("2026-10-05T12:00:00Z");
    private final AchievementCacheImpl cache = new AchievementCacheImpl();
    private final PlayerDataCacheImpl dirty = new PlayerDataCacheImpl();
    private final AchievementRequirementService requirements =
            mock(AchievementRequirementService.class);
    private final EventBus bus = new EventBus();
    private final List<AchievementUnlockedEvent> events = new CopyOnWriteArrayList<>();
    private final AchievementRequirement requirement = new QuestRequirements.Completed(5);

    private AchievementServiceImpl service(Map<String, Achievement> definitions) {
        bus.register(new Object() {
            @Subscribe
            public void unlocked(AchievementUnlockedEvent event) {
                events.add(event);
            }
        });
        var registry = new AchievementRegistry(definitions);
        return new AchievementServiceImpl(cache, registry, requirements,
                Clock.fixed(time, ZoneOffset.UTC), dirty, bus, new AchievementEvaluator(registry));
    }

    private Achievement definition(Set<String> prerequisites) {
        return new Achievement("Quests", "Complete quests", "Quests", AchievementRank.BRONZE,
                0, requirement, prerequisites);
    }

    @Test
    void completeLoad_ShouldUnlockFromExistingSourcesWithoutGuiAndRetainHistory() {
        var service = service(Map.of("quests", definition(Set.of())));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);
        service.completeLoad(player);
        service.completeLoad(player);
        service.getProgress(player, "quests");
        service.getAllAchievements(player);
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(0);
        service.sourceChanged(player,
                new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                AchievementTarget.All.INSTANCE));

        assertThat(events).hasSize(1);
        assertThat(cache.snapshot(player).unlocks()).containsEntry("quests", time);
        assertThat(dirty.isDirty(player)).isTrue();
    }

    @Test
    void unlock_ShouldProduceOneTransitionUnderConcurrentAttempts() throws Exception {
        var service = service(Map.of("quests", definition(Set.of())));
        service.completeLoad(player);
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);

        ConcurrentTestActions.runConcurrently(
                () -> service.tryUnlockAchievement(player, "quests"),
                () -> service.tryUnlockAchievement(player, "quests"));
        assertThat(events).hasSize(1);
        assertThat(cache.snapshot(player).unlocks()).containsEntry("quests", time);
    }

    @Test
    void completeLoad_ShouldReevaluateDependentsAndNeverReplayStoredUnlocks() {
        cache.replace(player, new AchievementSnapshot(
                Map.of("first", time.minusSeconds(60)), Map.of()));
        var service = service(Map.of(
                "first", definition(Set.of()), "second", definition(Set.of("first"))));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);
        service.completeLoad(player);

        assertThat(events).extracting(AchievementUnlockedEvent::achievementId)
                .containsExactly("second");
        assertThat(cache.snapshot(player).unlocks()).hasSize(2);
    }

    @Test
    void eventsDuringLoad_ShouldWaitAndApplyToLoadedCounters() {
        var service = service(Map.of("quests", definition(Set.of())));
        service.recordAction(player, new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(QuestTargetType.WOOD)));
        service.recordAction(player, new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(QuestTargetType.WOOD)));
        var key = new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(QuestTargetType.WOOD));
        cache.replace(player, new AchievementSnapshot(Map.of(), Map.of(key, 8L)));
        assertThat(events).isEmpty();
        assertThat(dirty.isDirty(player)).isFalse();

        service.completeLoad(player);
        assertThat(cache.snapshot(player).statistics()).containsEntry(key, 10L);
        assertThat(dirty.isDirty(player)).isTrue();
    }

    @Test
    void tryUnlock_ShouldPropagateSourceFailuresRatherThanTreatThemAsUnmetRequirements() {
        var service = service(Map.of("quests", definition(Set.of())));
        service.completeLoad(player);
        when(requirements.getProgress(player, requirement.progressKey()))
                .thenThrow(new IllegalStateException("Source unavailable"));

        assertThatThrownBy(() -> service.tryUnlockAchievement(player, "quests"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Source unavailable");
        assertThat(cache.snapshot(player).unlocks()).isEmpty();
        assertThat(events).isEmpty();
    }

    @Test
    void unlock_ShouldRejectIncompleteLoadAndUnmetPrerequisites() {
        var service = service(Map.of(
                "first", definition(Set.of()), "second", definition(Set.of("first"))));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);
        assertThatThrownBy(() -> service.unlockAchievement(player, "second"))
                .isInstanceOf(IllegalStateException.class);
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(0);
        service.completeLoad(player);
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);
        assertThat(service.tryUnlockAchievement(player, "second")).isEmpty();
        assertThat(events).isEmpty();
    }

    @Test
    void completeLoad_ShouldMeasureSharedSourceOnceAndEvaluateEachThresholdIndependently() {
        var first = new Achievement("First", "Complete quests", AchievementRank.BRONZE,
                new QuestRequirements.Completed(3));
        var second = new Achievement("Second", "Complete more quests", AchievementRank.SILVER,
                new QuestRequirements.Completed(5));
        var service = service(Map.of("first", first, "second", second));
        var key = first.requirement().progressKey();
        when(requirements.getProgress(player, key)).thenReturn(3);

        service.completeLoad(player);

        verify(requirements, times(1)).getProgress(player, key);
        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first");
        assertThat(events).extracting(AchievementUnlockedEvent::achievementId)
                .containsExactly("first");
    }

    @Test
    void completeLoad_ShouldSkipUnreadableDependentSourcesUntilPrerequisitesAreMet() {
        var skill = new SkillRequirements.Level(SkillType.MINING, 10);
        var dependent = new Achievement("Mining", "Reach level ten", "Skills",
                AchievementRank.BRONZE, 0, skill, Set.of("first"));
        var service = service(Map.of("first", definition(Set.of()), "dependent", dependent));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(0);
        when(requirements.getProgress(player, skill.progressKey()))
                .thenThrow(new IllegalStateException("Skill source unavailable"));

        service.completeLoad(player);
        assertThat(service.tryUnlockAchievement(player, "dependent")).isEmpty();

        verify(requirements, never()).getProgress(player, skill.progressKey());
        assertThat(cache.snapshot(player).unlocks()).isEmpty();
    }

    @Test
    void storedUnlock_ShouldBypassUnreadableSourcesAndRetainHistoricalIdentifiers() {
        cache.replace(player, new AchievementSnapshot(
                Map.of("quests", time, "removed-definition", time.minusSeconds(60)), Map.of()));
        var service = service(Map.of("quests", definition(Set.of())));
        when(requirements.getProgress(player, requirement.progressKey()))
                .thenThrow(new IllegalStateException("Quest source unavailable"));

        service.completeLoad(player);
        assertThat(service.tryUnlockAchievement(player, "quests")).isPresent();
        assertThat(service.unlockAchievement(player, "removed-definition").unlockedAt())
                .isEqualTo(time.minusSeconds(60));

        verify(requirements, never()).getProgress(player, requirement.progressKey());
        assertThat(events).isEmpty();
    }
}
