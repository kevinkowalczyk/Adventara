package io.github.kevinkowalczyk.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import io.github.kevinkowalczyk.adventara.testsupport.InMemorySkillStore;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Reference unit test: plain constructor, in-memory fake of the outbound port. See docs/testing.md. */
class SkillQueryServiceTest {

    private static final ExperienceCurve CURVE = level -> 1_000L * level;

    private final UUID player = UUID.randomUUID();
    private final InMemorySkillStore store = new InMemorySkillStore();
    private final SkillQueryService query = new SkillQueryService(store, CURVE);

    @Nested
    class LevelOf {

        @Test
        void returnsTheStoredLevel() {
            // Arrange
            store.put(player, new Skill(7, 0, SkillType.MINING));

            // Act
            int level = query.levelOf(player, SkillType.MINING);

            // Assert
            assertThat(level).isEqualTo(7);
        }

        @Test
        void isZeroWhenTheSkillIsNotStored() {
            // Act
            int level = query.levelOf(player, SkillType.MINING);

            // Assert
            assertThat(level).isZero();
        }
    }

    @Nested
    class SnapshotsOf {

        @Test
        void listsStoredSkillsInSkillTypeOrder() {
            // Arrange
            store.put(player, new Skill(3, 50, SkillType.WOODCUTTING));
            store.put(player, new Skill(9, 10, SkillType.MINING));

            // Act
            List<SkillSnapshot> snapshots = query.snapshotsOf(player);

            // Assert
            assertThat(snapshots).containsExactly(
                    new SkillSnapshot(9, 10, SkillType.MINING),
                    new SkillSnapshot(3, 50, SkillType.WOODCUTTING));
        }

        @Test
        void doesNotReflectLaterChangesToTheLiveSkill() {
            // Arrange
            Skill live = new Skill(2, 0, SkillType.MINING);
            store.put(player, live);

            // Act
            List<SkillSnapshot> snapshots = query.snapshotsOf(player);
            live.setLevel(8);

            // Assert
            assertThat(snapshots).containsExactly(new SkillSnapshot(2, 0, SkillType.MINING));
        }
    }

    @Nested
    class ProgressOf {

        @Test
        void coversEverySkillAndDefaultsMissingOnesToLevelOne() {
            // Arrange
            store.put(player, new Skill(4, 120, SkillType.COMBAT));

            // Act
            List<SkillProgress> progress = query.progressOf(player);

            // Assert
            assertThat(progress).extracting(SkillProgress::skillType).containsExactly(SkillType.values());
            assertThat(progress).filteredOn(entry -> entry.skillType() == SkillType.COMBAT)
                    .containsExactly(new SkillProgress(SkillType.COMBAT, 4, 120, 4_000));
            assertThat(progress).filteredOn(entry -> entry.skillType() == SkillType.MINING)
                    .containsExactly(new SkillProgress(SkillType.MINING, 1, 0, 1_000));
        }

        @Test
        void defaultsASingleMissingSkill() {
            // Act
            SkillProgress progress = query.progressOf(player, SkillType.FARMING);

            // Assert
            assertThat(progress).isEqualTo(new SkillProgress(SkillType.FARMING, 1, 0, 1_000));
        }
    }

    @Nested
    class LoadedProgressOf {

        @Test
        void listsOnlyStoredSkillsOfThatPlayer() {
            // Arrange
            store.put(player, new Skill(2, 5, SkillType.FARMING));

            // Act
            List<SkillProgress> progress = query.loadedProgressOf(player);
            List<SkillProgress> otherProgress = query.loadedProgressOf(UUID.randomUUID());

            // Assert
            assertThat(progress).containsExactly(new SkillProgress(SkillType.FARMING, 2, 5, 2_000));
            assertThat(otherProgress).isEmpty();
        }
    }
}
