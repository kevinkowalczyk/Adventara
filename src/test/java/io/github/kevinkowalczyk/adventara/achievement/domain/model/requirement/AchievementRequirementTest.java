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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class AchievementRequirementTest {
    @ParameterizedTest
    @MethodSource("requirements")
    void isMet_ShouldCompareEachConcreteConditionWithItsMeasuredThreshold(
            AchievementRequirement requirement) {
        AchievementProgressKey key = requirement.progressKey();
        assertThat(requirement.isMet(new AchievementContext(
                Map.of(key, requirement.requiredProgress() - 1)))).isFalse();
        assertThat(requirement.isMet(new AchievementContext(
                Map.of(key, requirement.requiredProgress())))).isTrue();
    }

    private static Stream<AchievementRequirement> requirements() {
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

    @Test
    void context_ShouldSnapshotMeasurementsAndRejectExternalMutation() {
        var key = new QuestRequirements.Completed(3).progressKey();
        var measured = new HashMap<>(Map.of(key, 3));
        var context = new AchievementContext(measured);
        measured.put(key, 0);
        assertThat(context.progress(key)).isEqualTo(3);
        assertThatThrownBy(() -> context.measurements().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void context_ShouldRejectMissingMeasurementsInsteadOfAssumingAnEmptySource() {
        var requirement = new QuestRequirements.Completed(3);
        assertThatThrownBy(() -> requirement.isMet(new AchievementContext(Map.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Missing achievement measurement");
    }

    @Test
    void context_ShouldRejectNegativeProgress() {
        var key = new QuestRequirements.Completed(3).progressKey();
        assertThatThrownBy(() -> new AchievementContext(Map.of(key, -1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void requirements_ShouldRejectInvalidThresholdsAndAbsentTypedTargets() {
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
