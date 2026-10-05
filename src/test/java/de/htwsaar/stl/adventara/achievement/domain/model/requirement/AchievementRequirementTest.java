package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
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
                new CompletedFightingQuestsRequirement(3),
                new CompletedWoodQuestsRequirement(3),
                new CompletedQuestsRequirement(3),
                new CompletedQuestRequirement(new AchievementTarget.QuestId("first")),
                new CompletedQuestsInCategoryRequirement(QuestType.FIGHTING, 3),
                new CompletedCampaignsRequirement(3),
                new CompletedCampaignRequirement(new AchievementTarget.CampaignId("first")),
                new SkillLevelRequirement(SkillType.MINING, 3),
                new DiscoveredStructuresRequirement(3),
                new DiscoveredStructureTypeRequirement(StructureType.VILLAGE, 3),
                new BrokenBlocksRequirement(3),
                new BrokenBlockTypeRequirement(new AchievementTarget.Block(QuestTargetType.WOOD), 3),
                new KilledEntitiesRequirement(3),
                new KilledEntityTypeRequirement(
                        new AchievementTarget.Entity(QuestTargetType.GOBLIN), 3));
    }

    @Test
    void context_ShouldSnapshotMeasurementsAndRejectExternalMutation() {
        var key = new CompletedQuestsRequirement(3).progressKey();
        var measured = new HashMap<>(Map.of(key, 3));
        var context = new AchievementContext(measured);
        measured.put(key, 0);
        assertThat(context.progress(key)).isEqualTo(3);
        assertThatThrownBy(() -> context.measurements().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void context_ShouldRejectMissingMeasurementsInsteadOfAssumingAnEmptySource() {
        var requirement = new CompletedQuestsRequirement(3);
        assertThatThrownBy(() -> requirement.isMet(new AchievementContext(Map.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Missing achievement measurement");
    }

    @Test
    void context_ShouldRejectNegativeProgress() {
        var key = new CompletedQuestsRequirement(3).progressKey();
        assertThatThrownBy(() -> new AchievementContext(Map.of(key, -1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void requirements_ShouldRejectInvalidThresholdsAndAbsentTypedTargets() {
        assertThatThrownBy(() -> new CompletedQuestsRequirement(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SkillLevelRequirement(SkillType.MINING, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CompletedQuestRequirement(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new BrokenBlockTypeRequirement(null, 3))
                .isInstanceOf(NullPointerException.class);
    }
}
