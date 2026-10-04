package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCacheImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCacheImpl;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCacheImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions.runConcurrently;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerCacheConcurrencyTest {

    private static final UUID PLAYER_ID = new UUID(0, 1);
    private static final UUID WORLD_ID = new UUID(0, 2);

    @Test
    void questProgressSnapshots_ShouldNotExposeLivePlayerMaps() {
        // Arrange
        QuestProgressCache cache = new QuestProgressCacheImpl(new PlayerDataCacheImpl());
        QuestProgress progress = new QuestProgress(Map.of(), Map.of());
        cache.put(PLAYER_ID, "first", progress);

        // Act
        Map<UUID, Map<String, QuestProgress>> snapshot = cache.getAllCached();
        cache.put(PLAYER_ID, "second", progress);
        Map<String, QuestProgress> removed = cache.remove(PLAYER_ID);

        // Assert
        assertThat(snapshot.get(PLAYER_ID)).as("snapshots must not grow with later cache writes").containsOnlyKeys("first");
        assertThatThrownBy(() -> snapshot.get(PLAYER_ID).clear()).as("inner quest maps must be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(removed::clear).as("removed quest data must also be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(cache.remove(PLAYER_ID)).as("removing a missing player must return an empty snapshot").isEmpty();
    }

    @Test
    void skillSnapshots_ShouldNotExposeLivePlayerMaps() {
        // Arrange
        SkillCache cache = new SkillCacheImpl(new PlayerDataCacheImpl());
        cache.saveSkill(PLAYER_ID, Skill.createDefault(SkillType.MINING));

        // Act
        Map<UUID, Map<SkillType, Skill>> snapshot = cache.getAllCached();
        cache.saveSkill(PLAYER_ID, Skill.createDefault(SkillType.COMBAT));
        Map<SkillType, Skill> removed = cache.remove(PLAYER_ID);

        // Assert
        assertThat(snapshot.get(PLAYER_ID)).as("later skills must not alter an earlier structural snapshot")
                .containsOnlyKeys(SkillType.MINING);
        assertThatThrownBy(() -> snapshot.get(PLAYER_ID).clear()).as("inner skill maps must be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(removed::clear).as("removed skill maps must be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void questProgressReads_ShouldTolerateConcurrentPlayerRemoval() throws Exception {
        // Arrange
        QuestProgressCache cache = new QuestProgressCacheImpl(new PlayerDataCacheImpl());
        QuestProgress progress = new QuestProgress(Map.of(), Map.of());
        AtomicInteger reads = new AtomicInteger();

        // Act
        runConcurrently(() -> {
            for (int iteration = 0; iteration < 10_000; iteration++) {
                cache.put(PLAYER_ID, "quest", progress);
                cache.remove(PLAYER_ID);
            }
        }, () -> {
            for (int iteration = 0; iteration < 10_000; iteration++) {
                cache.get(PLAYER_ID, "quest");
                cache.getAll(PLAYER_ID);
                reads.incrementAndGet();
            }
        });

        // Assert
        assertThat(reads.get())
                .as("player removal must not invalidate an in-progress lookup")
                .isEqualTo(10_000);
    }

    @Test
    void discoveries_ShouldReportOnlyOneConcurrentFirstDiscovery() throws Exception {
        // Arrange
        PlayerDiscoveryCache cache = new PlayerDiscoveryCacheImpl();
        StructureDiscovery discovery = new StructureDiscovery(StructureType.VILLAGE, 123);
        AtomicInteger firstDiscoveries = new AtomicInteger();
        Runnable discover = () -> {
            if (cache.add(PLAYER_ID, WORLD_ID, discovery)) {
                firstDiscoveries.incrementAndGet();
            }
        };

        // Act
        runConcurrently(discover, discover, discover, discover);

        // Assert
        assertThat(firstDiscoveries.get())
                .as("parallel encounters must not emit multiple first discoveries")
                .isEqualTo(1);
        assertThat(cache.getAll(PLAYER_ID).get(WORLD_ID))
                .as("the discovery must remain cached")
                .containsExactly(discovery);
    }

    @Test
    void achievementCollections_ShouldBeIndependentOfLaterCacheWrites() {
        // Arrange
        AchievementCache cache = new AchievementCacheImpl();
        AchievementType achievementType = AchievementType.values()[0];
        PlayerAchievement first = new PlayerAchievement(PLAYER_ID, achievementType, LocalDateTime.of(2026, 1, 1, 0, 0));
        cache.saveAchievement(first);

        // Act
        Collection<PlayerAchievement> snapshot = cache.getAllPlayerAchievements(PLAYER_ID);
        cache.saveAchievement(new PlayerAchievement(PLAYER_ID, achievementType, LocalDateTime.of(2026, 1, 2, 0, 0)));

        // Assert
        assertThat(snapshot)
                .as("a returned achievement collection must retain its original values")
                .containsExactly(first);

        assertThatThrownBy(snapshot::clear)
                .as("callers must not remove achievements through a collection view")
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
