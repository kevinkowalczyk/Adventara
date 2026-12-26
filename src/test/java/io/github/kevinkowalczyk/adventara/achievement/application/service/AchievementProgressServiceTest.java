package io.github.kevinkowalczyk.adventara.achievement.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementUnlockedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.SkillRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions;
import io.github.kevinkowalczyk.adventara.testsupport.FakeAchievementSources;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class AchievementProgressServiceTest {
    private final UUID player = UUID.randomUUID();
    private final Instant time = Instant.parse("2026-10-05T12:00:00Z");
    private final PlayerDataCache dirty = new PlayerDataCache();
    private final AchievementCache cache = new AchievementCache(dirty);
    private final FakeAchievementSources sourceValues = new FakeAchievementSources();
    private final AchievementSourceProgress sources =
            new AchievementSourceProgress(sourceValues.providers());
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
                Clock.fixed(time, ZoneOffset.UTC),
                new GreenrobotDomainEventPublisher(bus));
        overviewService = new AchievementOverviewService(cache, registry, sources);
    }

    private Achievement definition(Set<String> prerequisites) {
        return new Achievement("Quests", "Complete quests", "Quests", AchievementRank.BRONZE,
                0, requirement, prerequisites);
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

    @Nested
    class WithoutAchievements {

        @Test
        void neitherCountsNorStoresProgress() {
            // Arrange
            givenService(Map.of());
            service.recordAction(player, blockStatistic());
            service.completeLoad(player);

            // Act
            service.recordAction(player, blockStatistic());
            observeQuest("quest");

            // Assert
            assertThat(cache.<Boolean>withPlayer(player, state -> state.statistics().isEmpty()
                    && state.observations().isEmpty() && state.pending().isEmpty())).isTrue();
            assertThat(progressEvents).isEmpty();
            assertThat(overviewService.overview(player).ready()).isTrue();
            assertThat(overviewService.overview(player).entries()).isEmpty();
        }

        private AchievementStatisticKey blockStatistic() {
            return new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                    new AchievementTarget.Block(new BlockKey("minecraft:stone")));
        }
    }

    @Nested
    class CompleteLoad {

        @Test
        void unlocksFromExistingSourcesWithoutGuiAndRetainsHistory() {
            // Arrange
            givenService(Map.of("quests", definition(Set.of())));
            sourceValues.set(requirement.progressKey(), 5);

            // Act
            service.completeLoad(player);
            service.completeLoad(player);

            // Assert
            assertThat(progressOf("quests")).isEqualTo(5);
            assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("quests");

            // Arrange
            sourceValues.set(requirement.progressKey(), 0);

            // Act
            observeQuest("quest-a");

            // Assert
            assertThat(events).hasSize(1);
            assertThat(cache.snapshot(player).unlocks()).containsEntry("quests", time);
            assertThat(dirty.isDirty(player)).isTrue();
        }

        @Test
        void reevaluatesDependentsAndNeverReplaysStoredUnlocks() {
            // Arrange
            cache.replace(player, new AchievementSnapshot(
                    Map.of("first", time.minusSeconds(60)), Map.of()));
            givenService(Map.of(
                    "first", definition(Set.of()), "second", definition(Set.of("first"))));
            sourceValues.set(requirement.progressKey(), 5);

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(events).extracting(AchievementUnlockedEvent::achievementId)
                    .containsExactly("second");
            assertThat(cache.snapshot(player).unlocks()).hasSize(2);
        }

        @Test
        void clearsFailureAfterSuccessfulRetry() {
            // Arrange
            givenService(Map.of("quests", definition(Set.of())));
            cache.withPlayer(player, state -> {
                state.setLoadFailed(true);
                return null;
            });
            assertThat(overviewService.overview(player).failed()).isTrue();

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(overviewService.overview(player).ready()).isTrue();
            boolean loadFailed = cache.withPlayer(player, state -> state.loadFailed());
            assertThat(loadFailed).isFalse();
            assertThat(overviewService.overview(player).failed()).isFalse();
        }

        @Test
        void measuresSharedSourceOnceAndEvaluatesEachThresholdIndependently() {
            // Arrange
            var first = new Achievement("First", "Complete quests", AchievementRank.BRONZE,
                    new QuestRequirements.Completed(3));
            var second = new Achievement("Second", "Complete more quests", AchievementRank.SILVER,
                    new QuestRequirements.Completed(5));
            givenService(Map.of("first", first, "second", second));
            var key = first.requirement().progressKey();
            sourceValues.set(key, 3);

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(sourceValues.reads(key)).isEqualTo(1);
            assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first");
            assertThat(events).extracting(AchievementUnlockedEvent::achievementId)
                    .containsExactly("first");
        }

        @Test
        void skipsUnreadableDependentSourcesUntilPrerequisitesAreMet() {
            // Arrange
            var skill = new SkillRequirements.Level(SkillType.MINING, 10);
            var dependent = new Achievement("Mining", "Reach level ten", "Skills",
                    AchievementRank.BRONZE, 0, skill, Set.of("first"));
            givenService(Map.of("first", definition(Set.of()), "dependent", dependent));
            sourceValues.set(requirement.progressKey(), 0);
            sourceValues.fail(skill.progressKey(),
                    new IllegalStateException("Skill source unavailable"));

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(sourceValues.reads(skill.progressKey())).isZero();
            assertThat(cache.snapshot(player).unlocks()).isEmpty();
        }

        @Test
        void eventsDuringLoadWaitAndApplyToLoadedCounters() {
            // Arrange
            givenService(Map.of("quests", definition(Set.of())));
            service.recordAction(player, new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                    new AchievementTarget.Block(BlockKey.minecraft("oak_log"))));
            service.recordAction(player, new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                    new AchievementTarget.Block(BlockKey.minecraft("oak_log"))));
            var key = new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                    new AchievementTarget.Block(BlockKey.minecraft("oak_log")));
            cache.replace(player, new AchievementSnapshot(Map.of(), Map.of(key, 8L)));

            // Assert
            assertThat(events).isEmpty();
            assertThat(dirty.isDirty(player)).isFalse();

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(cache.snapshot(player).statistics())
                    .containsEntry(key, 10L)
                    .containsEntry(key.aggregate(), 2L);
            assertThat(dirty.isDirty(player)).isTrue();
        }

        @Test
        void storedUnlockBypassesUnreadableSourcesAndRetainsHistoricalIdentifiers() {
            // Arrange
            cache.replace(player, new AchievementSnapshot(
                    Map.of("quests", time, "removed-definition", time.minusSeconds(60)), Map.of()));
            givenService(Map.of("quests", definition(Set.of())));
            sourceValues.fail(requirement.progressKey(),
                    new IllegalStateException("Quest source unavailable"));

            // Act
            service.completeLoad(player);

            // Assert
            assertThat(sourceValues.reads(requirement.progressKey())).isZero();
            assertThat(cache.snapshot(player).unlocks())
                    .containsEntry("removed-definition", time.minusSeconds(60));
            assertThat(events).isEmpty();
        }
    }

    @Nested
    class Observation {

        @Test
        void producesOneTransitionUnderConcurrentAttempts() throws Exception {
            // Arrange
            givenService(Map.of("quests", definition(Set.of())));
            service.completeLoad(player);
            sourceValues.set(requirement.progressKey(), 5);

            // Act
            ConcurrentTestActions.runConcurrently(
                    () -> observeQuest("quest-a"),
                    () -> observeQuest("quest-b"));

            // Assert
            assertThat(events).hasSize(1);
            assertThat(cache.snapshot(player).unlocks()).containsEntry("quests", time);
        }

        @Test
        void unlocksNewlySatisfiedAchievementsAndNotifiesOnlyAffectedProgress() {
            // Arrange
            var unrelated = new Achievement("Mining", "Reach level ten", AchievementRank.BRONZE,
                    new SkillRequirements.Level(SkillType.MINING, 10));
            givenService(Map.of("quests", definition(Set.of()), "mining", unrelated));
            service.completeLoad(player);
            sourceValues.set(requirement.progressKey(), 5);

            // Act
            observeQuest("quest-a");

            // Assert
            assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("quests");
            assertThat(events).containsExactly(new AchievementUnlockedEvent(player, "quests", time));
            assertThat(progressEvents).containsExactly(
                    new AchievementProgressChangedEvent(player, "quests"));
            assertThat(dirty.isDirty(player)).isTrue();
        }

        @Test
        void evaluatesDependentsImmediatelyInTheSamePass() {
            // Arrange
            givenService(Map.of(
                    "first", definition(Set.of()), "second", definition(Set.of("first"))));
            service.completeLoad(player);
            sourceValues.set(requirement.progressKey(), 5);

            // Act
            observeQuest("quest-a");

            // Assert
            assertThat(cache.snapshot(player).unlocks()).containsOnlyKeys("first", "second");
            assertThat(events).extracting(AchievementUnlockedEvent::achievementId)
                    .containsExactly("first", "second");
        }

        @Test
        void propagatesSourceFailuresRatherThanTreatingThemAsUnmetRequirements() {
            // Arrange
            givenService(Map.of("quests", definition(Set.of())));
            service.completeLoad(player);
            sourceValues.fail(requirement.progressKey(),
                    new IllegalStateException("Source unavailable"));

            // Act & Assert
            assertThatThrownBy(() -> observeQuest("quest-a"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Source unavailable");

            // Assert
            assertThat(cache.snapshot(player).unlocks()).isEmpty();
            assertThat(events).isEmpty();
        }
    }

    @Nested
    class Overview {

        @Test
        void reflectsLoadingProgressAndBlockedPrerequisites() {
            // Arrange
            givenService(Map.of(
                    "first", definition(Set.of()), "second", definition(Set.of("first"))));
            sourceValues.set(requirement.progressKey(), 4);

            // Assert
            assertThat(overviewService.overview(player).ready()).isFalse();
            assertThat(overviewService.overview(player).entries()).isEmpty();

            // Act
            service.completeLoad(player);

            // Assert
            var overview = overviewService.overview(player);
            assertThat(overview.ready()).isTrue();
            assertThat(overview.entries()).hasSize(2).allSatisfy(entry -> {
                assertThat(entry.progress()).isEqualTo(4);
                assertThat(entry.unlockedAt()).isNull();
                assertThat(entry.prerequisitesMet()).isEqualTo(entry.achievementId().equals("first"));
            });
        }
    }
}
