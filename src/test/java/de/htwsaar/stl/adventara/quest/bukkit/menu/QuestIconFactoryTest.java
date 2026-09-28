package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class QuestIconFactoryTest {

    private QuestIconFactory iconFactory;

    @BeforeEach
    void setUp() {
        iconFactory = new QuestIconFactory();
    }

    @ParameterizedTest
    @MethodSource("representativeTargetIcons")
    void iconFor_ShouldSelectMaterialMatchingObjectiveTarget(
            QuestTargetType target,
            Material expectedMaterial
    ) {
        // Arrange
        Quest quest = questWithObjectives(target);

        // Act
        Material material = iconFactory.iconFor(quest);

        // Assert
        assertThat(material)
                .as("quest icon should visually represent its objective target")
                .isEqualTo(expectedMaterial);
    }

    @Test
    void iconFor_ShouldUseFirstObjectiveAsConfiguredDisplayIcon() {
        // Arrange
        Quest quest = questWithObjectives(QuestTargetType.WOOD, QuestTargetType.ALIEN);

        // Act
        Material material = iconFactory.iconFor(quest);

        // Assert
        assertThat(material)
                .as("YAML objective order should give authors deterministic control over the icon")
                .isEqualTo(Material.OAK_LOG);
    }


    private Quest questWithObjectives(QuestTargetType... targets) {
        Quest quest = new Quest();
        quest.setObjectives(Stream.of(targets).map(this::objective).toList());
        return quest;
    }

    private Objective objective(QuestTargetType target) {
        return new ProgressObjective("test_objective", "Test objective", target, 1);
    }

    private static Stream<Arguments> representativeTargetIcons() {
        return Stream.of(
                Arguments.of(QuestTargetType.BANDIT, Material.CROSSBOW),
                Arguments.of(QuestTargetType.SPIDER, Material.SPIDER_EYE),
                Arguments.of(QuestTargetType.COW, Material.LEATHER),
                Arguments.of(QuestTargetType.DIAMOND, Material.DIAMOND),
                Arguments.of(QuestTargetType.WHEAT, Material.WHEAT),
                Arguments.of(QuestTargetType.FLAME_SPIRIT, Material.BLAZE_POWDER)
        );
    }
}
