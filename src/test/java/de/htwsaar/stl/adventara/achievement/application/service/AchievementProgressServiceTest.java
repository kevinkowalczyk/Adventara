package de.htwsaar.stl.adventara.achievement.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.application.port.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementProgressChangedEvent;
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
import de.htwsaar.stl.adventara.achievement.application.port.AchievementDefinitionSource;
import de.htwsaar.stl.adventara.achievement.application.port.AchievementStateStore;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementEvaluator;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.Test;

public class AchievementProgressServiceTest {
    private final UUID player = UUID.randomUUID();
    private final Instant time = Instant.parse("2026-10-05T12:00:00Z");
    private final AchievementCacheImpl cache = new AchievementCacheImpl();
    private final PlayerDataCacheImpl dirty = new PlayerDataCacheImpl();
    private final AchievementRequirementProvider requirements =
            mock(AchievementRequirementProvider.class);
    private final AchievementSourceProgress sources = new AchievementSourceProgress(
            Arrays.stream(AchievementRequirementType.values())
                    .<AchievementRequirementProvider>map(type -> new ForwardingProvider(type))
                    .toList());
    private final EventBus bus = new EventBus();
    private final List<AchievementUnlockedEvent> events = new CopyOnWriteArrayList<>();
    private final List<AchievementProgressChangedEvent> progressEvents =
            new CopyOnWriteArrayList<>();
    private final AchievementRequirement requirement = new QuestRequirements.Completed(5);

    private AchievementProgressService service;
    private AchievementOverviewService overviewService;

    private void givenService(Map<String, Achievement> definitions) {
        bus.register(new EventRecorder(events, progressEvents));
        var registry = new AchievementRegistry(definitions);
        service = new AchievementProgressService(cache, registry, sources,
                Clock.fixed(time, ZoneOffset.UTC), dirty,
                new GreenrobotDomainEventPublisher(bus), new AchievementEvaluator(registry));
        overviewService = new AchievementOverviewService(cache, registry, sources,
                new AchievementEvaluator(registry));
    }

    private Achievement definition(Set<String> prerequisites) {
        return new Achievement("Quests", "Complete quests", "Quests", AchievementRank.BRONZE,
                0, requirement, prerequisites);
    }

    /** Routes every source type to the single stubbed provider mock. */
    private final class ForwardingProvider implements AchievementRequirementProvider {
        private final AchievementRequirementType type;

        private ForwardingProvider(AchievementRequirementType type) {
            this.type = type;
        }

        @Override
        public int getProgress(UUID playerId, AchievementProgressKey key) {
            return requirements.getProgress(playerId, key);
        }

        @Override
        public AchievementRequirementType getSupportedType() {
            return type;
        }
    }

    public static final class EventRecorder {
        private final List<AchievementUnlockedEvent> unlockedEvents;
        private final List<AchievementProgressChangedEvent> progressEvents;

        private EventRecorder(
                List<AchievementUnlockedEvent> unlockedEvents,
                List<AchievementProgressChangedEvent> progressEvents) {
            this.unlockedEvents = unlockedEvents;
            this.progressEvents = progressEvents;
        }

        @Subscribe
        public void unlocked(AchievementUnlockedEvent event) {
            unlockedEvents.add(event);
        }

        @Subscribe
        public void progressChanged(AchievementProgressChangedEvent event) {
            progressEvents.add(event);
        }
    }

    private AchievementProgressKey sourceKey() {
        return requirement.progressKey();
    }

    private int progressOf(String achievementId) {
        return overviewService.overview(player).entries().stream()
                .filter(entry -> entry.achievementId().equals(achievementId))
                .findFirst().orElseThrow().progress();
    }

    private void observeQuest(String identity) {
        service.observeSource(player, sourceKey(), identity, 1);
    }

    @Test
    void completeLoad_ShouldUnlockFromExistingSourcesWithoutGuiAndRetainHistory() {
        givenService(Map.of("quests", definition(Set.of())));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);
        service.completeLoad(player);
        service.completeLoad(player);
        assertThat(progressOf("quests")).isEqualTo(5);
        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("quests");
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(0);
        observeQuest("quest-a");

        assertThat(events).hasSize(1);
        assertThat(cache.snapshot(player).unlocks()).containsEntry("quests", time);
        assertThat(dirty.isDirty(player)).isTrue();
    }

    @Test
    void observation_ShouldProduceOneTransitionUnderConcurrentAttempts() throws Exception {
        givenService(Map.of("quests", definition(Set.of())));
        service.completeLoad(player);
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);

        ConcurrentTestActions.runConcurrently(
                () -> observeQuest("quest-a"),
                () -> observeQuest("quest-b"));
        assertThat(events).hasSize(1);
        assertThat(cache.snapshot(player).unlocks()).containsEntry("quests", time);
    }

    @Test
    void observation_ShouldUnlockNewlySatisfiedAchievementsAndNotifyOnlyAffectedProgress() {
        var unrelated = new Achievement("Mining", "Reach level ten", AchievementRank.BRONZE,
                new SkillRequirements.Level(SkillType.MINING, 10));
        givenService(Map.of("quests", definition(Set.of()), "mining", unrelated));
        service.completeLoad(player);
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);

        observeQuest("quest-a");

        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("quests");
        assertThat(events).containsExactly(new AchievementUnlockedEvent(player, "quests", time));
        assertThat(progressEvents).containsExactly(
                new AchievementProgressChangedEvent(player, "quests"));
        assertThat(dirty.isDirty(player)).isTrue();
    }

    @Test
    void overview_ShouldReflectLoadingProgressAndBlockedPrerequisites() {
        givenService(Map.of(
                "first", definition(Set.of()), "second", definition(Set.of("first"))));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(4);
        assertThat(overviewService.overview(player).ready()).isFalse();
        assertThat(overviewService.overview(player).entries()).isEmpty();

        service.completeLoad(player);

        var overview = overviewService.overview(player);
        assertThat(overview.ready()).isTrue();
        assertThat(overview.entries()).hasSize(2).allSatisfy(entry -> {
            assertThat(entry.progress()).isEqualTo(4);
            assertThat(entry.unlockedAt()).isNull();
            assertThat(entry.prerequisitesMet()).isEqualTo(entry.achievementId().equals("first"));
        });
    }

    @Test
    void completeLoad_ShouldClearFailureAfterSuccessfulRetry() {
        givenService(Map.of("quests", definition(Set.of())));
        cache.withPlayer(player, state -> {
            state.setLoadFailed(true);
            return null;
        });
        assertThat(overviewService.overview(player).failed()).isTrue();

        service.completeLoad(player);

        assertThat(overviewService.overview(player).ready()).isTrue();
        boolean loadFailed = cache.withPlayer(player, state -> state.loadFailed());
        assertThat(loadFailed).isFalse();
        assertThat(overviewService.overview(player).failed()).isFalse();
    }

    @Test
    void observation_ShouldEvaluateDependentsImmediatelyInTheSamePass() {
        givenService(Map.of(
                "first", definition(Set.of()), "second", definition(Set.of("first"))));
        service.completeLoad(player);
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);

        observeQuest("quest-a");

        assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first", "second");
        assertThat(events).extracting(AchievementUnlockedEvent::achievementId)
                .containsExactly("first", "second");
    }

    @Test
    void completeLoad_ShouldReevaluateDependentsAndNeverReplayStoredUnlocks() {
        cache.replace(player, new AchievementSnapshot(
                Map.of("first", time.minusSeconds(60)), Map.of()));
        givenService(Map.of(
                "first", definition(Set.of()), "second", definition(Set.of("first"))));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(5);
        service.completeLoad(player);

        assertThat(events).extracting(AchievementUnlockedEvent::achievementId)
                .containsExactly("second");
        assertThat(cache.snapshot(player).unlocks()).hasSize(2);
    }

    @Test
    void eventsDuringLoad_ShouldWaitAndApplyToLoadedCounters() {
        givenService(Map.of("quests", definition(Set.of())));
        service.recordAction(player, new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(BlockKey.minecraft("oak_log"))));
        service.recordAction(player, new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(BlockKey.minecraft("oak_log"))));
        var key = new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(BlockKey.minecraft("oak_log")));
        cache.replace(player, new AchievementSnapshot(Map.of(), Map.of(key, 8L)));
        assertThat(events).isEmpty();
        assertThat(dirty.isDirty(player)).isFalse();

        service.completeLoad(player);
        assertThat(cache.snapshot(player).statistics())
                .containsEntry(key, 10L)
                .containsEntry(key.aggregate(), 2L);
        assertThat(dirty.isDirty(player)).isTrue();
    }

    @Test
    void observation_ShouldPropagateSourceFailuresRatherThanTreatThemAsUnmetRequirements() {
        givenService(Map.of("quests", definition(Set.of())));
        service.completeLoad(player);
        when(requirements.getProgress(player, requirement.progressKey()))
                .thenThrow(new IllegalStateException("Source unavailable"));

        assertThatThrownBy(() -> observeQuest("quest-a"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Source unavailable");
        assertThat(cache.snapshot(player).unlocks()).isEmpty();
        assertThat(events).isEmpty();
    }

    @Test
    void completeLoad_ShouldMeasureSharedSourceOnceAndEvaluateEachThresholdIndependently() {
        var first = new Achievement("First", "Complete quests", AchievementRank.BRONZE,
                new QuestRequirements.Completed(3));
        var second = new Achievement("Second", "Complete more quests", AchievementRank.SILVER,
                new QuestRequirements.Completed(5));
        givenService(Map.of("first", first, "second", second));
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
        givenService(Map.of("first", definition(Set.of()), "dependent", dependent));
        when(requirements.getProgress(player, requirement.progressKey())).thenReturn(0);
        when(requirements.getProgress(player, skill.progressKey()))
                .thenThrow(new IllegalStateException("Skill source unavailable"));

        service.completeLoad(player);

        verify(requirements, never()).getProgress(player, skill.progressKey());
        assertThat(cache.snapshot(player).unlocks()).isEmpty();
    }

    @Test
    void storedUnlock_ShouldBypassUnreadableSourcesAndRetainHistoricalIdentifiers() {
        cache.replace(player, new AchievementSnapshot(
                Map.of("quests", time, "removed-definition", time.minusSeconds(60)), Map.of()));
        givenService(Map.of("quests", definition(Set.of())));
        when(requirements.getProgress(player, requirement.progressKey()))
                .thenThrow(new IllegalStateException("Quest source unavailable"));

        service.completeLoad(player);

        verify(requirements, never()).getProgress(player, requirement.progressKey());
        assertThat(cache.snapshot(player).unlocks())
                .containsEntry("removed-definition", time.minusSeconds(60));
        assertThat(events).isEmpty();
    }
}
