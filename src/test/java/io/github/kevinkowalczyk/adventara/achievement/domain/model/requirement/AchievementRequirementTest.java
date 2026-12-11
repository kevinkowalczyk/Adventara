package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class AchievementRequirementTest {

    @Nested
    class IsMet {

        @ParameterizedTest
        @MethodSource("requirements")
        void comparesEachConcreteConditionWithItsMeasuredThreshold(
                AchievementRequirement requirement) {
            // Arrange
            AchievementProgressKey key = requirement.progressKey();

            // Act
            boolean belowThreshold = requirement.isMet(new AchievementContext(
                    Map.of(key, requirement.requiredProgress() - 1)));
            boolean atThreshold = requirement.isMet(new AchievementContext(
                    Map.of(key, requirement.requiredProgress())));

            // Assert
            assertThat(belowThreshold).isFalse();
            assertThat(atThreshold).isTrue();
        }

        static Stream<AchievementRequirement> requirements() {
            return Stream.of(
                    new QuestRequirements.Fighting(3),
                    new QuestRequirements.Wood(3),
                    new QuestRequirements.Completed(3),
                    new QuestRequirements.SpecificQuest(new AchievementTarget.QuestId("first")),
                    new QuestRequirements.InCategory(QuestType.FIGHTING, 3),
                    new CampaignRequirements.Completed(3),
                    new CampaignRequirements.SpecificCampaign(
                            new AchievementTarget.CampaignId("first")),
                    new SkillRequirements.Level(SkillType.MINING, 3),
                    new StructureRequirements.Discovered(3),
                    new StructureRequirements.OfType(StructureType.VILLAGE, 3),
                    new BlockRequirements.Broken(3),
                    new BlockRequirements.OfType(new AchievementTarget.Block(BlockKey.minecraft("oak_log")), 3),
                    new EntityRequirements.Killed(3),
                    new EntityRequirements.OfType(
                            new AchievementTarget.Entity(EnemyKey.minecraft("zombie")), 3));
        }
    }

    @Nested
    class Context {

        @Test
        void snapshotsMeasurementsAndRejectsExternalMutation() {
            // Arrange
            var key = new QuestRequirements.Completed(3).progressKey();
            var measured = new HashMap<>(Map.of(key, 3));
            var context = new AchievementContext(measured);
            measured.put(key, 0);

            // Act
            int progress = context.progress(key);

            // Assert
            assertThat(progress).isEqualTo(3);
            assertThatThrownBy(() -> context.measurements().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void rejectsMissingMeasurementsInsteadOfAssumingAnEmptySource() {
            // Arrange
            var requirement = new QuestRequirements.Completed(3);

            // Act & Assert
            assertThatThrownBy(() -> requirement.isMet(new AchievementContext(Map.of())))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Missing achievement measurement");
        }

        @Test
        void rejectsNegativeProgress() {
            // Arrange
            var key = new QuestRequirements.Completed(3).progressKey();

            // Act & Assert
            assertThatThrownBy(() -> new AchievementContext(Map.of(key, -1)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class Requirements {

        @Test
        void rejectInvalidThresholdsAndAbsentTypedTargets() {
            // Act & Assert
            assertThatThrownBy(() -> new QuestRequirements.Completed(0))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new SkillRequirements.Level(SkillType.MINING, -1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new QuestRequirements.SpecificQuest(null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new BlockRequirements.OfType(null, 3))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}
