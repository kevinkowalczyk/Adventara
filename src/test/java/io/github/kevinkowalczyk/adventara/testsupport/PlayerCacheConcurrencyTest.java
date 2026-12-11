package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import static io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions.runConcurrently;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLogSnapshot;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerCacheConcurrencyTest {

    private static final UUID PLAYER_ID = new UUID(0, 1);
    private static final WorldId WORLD_ID = WorldId.of(new UUID(0, 2));
    private static final QuestId TIMBER = QuestId.of("timber");
    private static final ObjectiveKey OAK_LOGS = ObjectiveKey.of("oak_logs");
    private static final Quest TIMBER_QUEST = Quest.builder()
            .id(TIMBER)
            .objectives(List.of(new BlockObjective(OAK_LOGS, "Oak logs", BlockKey.minecraft("oak_log"), 5)))
            .build();

    @Nested
    class Snapshots {

        @Test
        void questLogSnapshotsDoNotExposeLiveProgress() {
            // Arrange
            QuestStatusCache cache = new QuestStatusCache(new PlayerDataCache());
            QuestLog log = QuestLog.empty(PLAYER_ID);
            log.overrideStatus(TIMBER_QUEST, QuestStatus.ACTIVE);
            cache.put(log);

            // Act
            List<QuestLogSnapshot> snapshot = cache.getAllCached();
            log.recordBlockBreak(new BlockSource(BlockKey.minecraft("oak_log"), true, false), List.of(TIMBER_QUEST));
            cache.remove(PLAYER_ID);

            // Assert
            PlayerQuestProgress cached = snapshot.getFirst().progress();
            assertThat(cached.amountOf(TIMBER, OAK_LOGS)).as("later progress must not alter an earlier snapshot")
                    .isZero();
            assertThat(log.amountOf(TIMBER, OAK_LOGS)).isEqualTo(1);
            assertThatThrownBy(() -> cached.quests().clear()).as("quest maps must be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThat(cache.snapshotOf(PLAYER_ID)).as("a removed log must leave no snapshot").isEmpty();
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
        void questLogReadsTolerateConcurrentPlayerRemoval() throws Exception {
            // Arrange
            QuestStatusCache cache = new QuestStatusCache(new PlayerDataCache());
            QuestLog log = QuestLog.empty(PLAYER_ID);
            AtomicInteger reads = new AtomicInteger();

            // Act
            runConcurrently(() -> {
                for (int iteration = 0; iteration < 10_000; iteration++) {
                    cache.put(log);
                    cache.remove(PLAYER_ID);
                }
            }, () -> {
                for (int iteration = 0; iteration < 10_000; iteration++) {
                    cache.find(PLAYER_ID);
                    cache.snapshotOf(PLAYER_ID);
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
