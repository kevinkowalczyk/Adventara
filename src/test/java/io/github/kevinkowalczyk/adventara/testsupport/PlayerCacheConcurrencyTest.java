package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import static io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions.runConcurrently;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerCacheConcurrencyTest {

    private static final UUID PLAYER_ID = new UUID(0, 1);
    private static final WorldId WORLD_ID = WorldId.of(new UUID(0, 2));

    @Nested
    class Snapshots {

        @Test
        void questProgressDoesNotExposeLivePlayerMaps() {
            // Arrange
            QuestProgressCache cache = new QuestProgressCache(new PlayerDataCache());
            QuestProgress progress = new QuestProgress(Map.of(), Map.of());
            cache.put(PLAYER_ID, QuestId.of("first"), progress);

            // Act
            List<PlayerQuestProgress> snapshot = cache.getAllCached();
            cache.put(PLAYER_ID, QuestId.of("second"), progress);
            PlayerQuestProgress removed = cache.remove(PLAYER_ID);

            // Assert
            PlayerQuestProgress cached = snapshot.getFirst();
            assertThat(cached.quests()).as("snapshots must not grow with later cache writes").containsOnlyKeys(QuestId.of("first"));
            assertThatThrownBy(() -> cached.quests().clear()).as("quest maps must be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> removed.quests().clear()).as("removed quest data must also be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);

            // Act
            boolean missingPlayerIsEmpty = cache.remove(PLAYER_ID).isEmpty();

            // Assert
            assertThat(missingPlayerIsEmpty).as("removing a missing player must return an empty snapshot").isTrue();
        }

        @Test
        void skillsDoNotExposeLivePlayerMaps() {
            // Arrange
            SkillCache cache = new SkillCache(new PlayerDataCache());
            cache.saveSkill(PLAYER_ID, Skill.createDefault(SkillType.MINING));

            // Act
            List<PlayerSkills> snapshot = cache.getAllCached();
            cache.saveSkill(PLAYER_ID, Skill.createDefault(SkillType.COMBAT));
            PlayerSkills removed = cache.remove(PLAYER_ID);

            // Assert
            PlayerSkills cached = snapshot.getFirst();
            assertThat(cached.skills()).as("later skills must not alter an earlier structural snapshot")
                    .containsOnlyKeys(SkillType.MINING);
            assertThatThrownBy(() -> cached.skills().clear()).as("skill maps must be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> removed.skills().clear()).as("removed skill maps must be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class ConcurrentRemoval {

        @Test
        void questProgressReadsTolerateConcurrentPlayerRemoval() throws Exception {
            // Arrange
            QuestProgressCache cache = new QuestProgressCache(new PlayerDataCache());
            QuestProgress progress = new QuestProgress(Map.of(), Map.of());
            AtomicInteger reads = new AtomicInteger();

            // Act
            runConcurrently(() -> {
                for (int iteration = 0; iteration < 10_000; iteration++) {
                    cache.put(PLAYER_ID, QuestId.of("quest"), progress);
                    cache.remove(PLAYER_ID);
                }
            }, () -> {
                for (int iteration = 0; iteration < 10_000; iteration++) {
                    cache.get(PLAYER_ID, QuestId.of("quest"));
                    cache.getAll(PLAYER_ID);
                    reads.incrementAndGet();
                }
            });

            // Assert
            assertThat(reads.get())
                    .as("player removal must not invalidate an in-progress lookup")
                    .isEqualTo(10_000);
        }
    }

    @Nested
    class Discovery {

        @Test
        void reportsOnlyOneConcurrentFirstDiscovery() throws Exception {
            // Arrange
            PlayerDiscoveryCache cache = new PlayerDiscoveryCache(new PlayerDataCache());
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
            assertThat(cache.getAll(PLAYER_ID).byWorld().get(WORLD_ID))
                    .as("the discovery must remain cached")
                    .containsExactly(discovery);
        }
    }
}
