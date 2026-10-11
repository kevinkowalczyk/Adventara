package de.htwsaar.stl.adventara.quest.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.StructureObjective;
import java.util.List;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class QuestIconFactoryTest {

    private final QuestIconFactory iconFactory = new QuestIconFactory();

    @Test
    void iconFor_ShouldUseFirstSupportedObjectiveInDefinitionOrder() {
        // Arrange
        Quest quest = questWithObjectives(
                new BlockTagObjective("logs", "Logs", BlockTagKey.minecraft("logs"), 1),
                new EntityKillObjective("zombie", "Zombie", EnemyKey.minecraft("zombie"), 1));

        // Act
        Material icon = iconFactory.iconFor(quest);

        // Assert
        assertThat(icon).isEqualTo(Material.OAK_LOG);
    }

    @Test
    void iconFor_ShouldRepresentStructureDiscoveryWithAMap() {
        // Arrange
        Quest quest = questWithObjectives(
                new StructureObjective("village", "Village", StructureType.VILLAGE, 1));

        // Act
        Material icon = iconFactory.iconFor(quest);

        // Assert
        assertThat(icon).isEqualTo(Material.MAP);
    }

    @Test
    void iconFor_ShouldRepresentAConcreteEnemyWithItsSpawnEgg() {
        // Arrange
        Quest quest = questWithObjectives(
                new EntityKillObjective("zombie", "Zombie", EnemyKey.minecraft("zombie"), 1));

        // Act
        Material icon = iconFactory.iconFor(quest);

        // Assert
        assertThat(icon).isEqualTo(Material.ZOMBIE_SPAWN_EGG);
    }

    /** Builds only the display data needed for icon selection. */
    private Quest questWithObjectives(Objective... objectives) {
        Quest quest = new Quest();
        quest.setObjectives(List.of(objectives));
        return quest;
    }
}
