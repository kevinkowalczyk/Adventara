package de.htwsaar.stl.adventara.quest.bukkit.menu.card;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.StructureObjective;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuestIconsTest {

    @Test
    void iconKey_ShouldUseTheFirstObjectiveInDefinitionOrder() {
        Quest quest = questWithObjectives(
                new BlockTagObjective("logs", "Logs", BlockTagKey.minecraft("logs"), 1),
                new EntityKillObjective("zombie", "Zombie", EnemyKey.minecraft("zombie"), 1));

        assertThat(QuestIcons.iconKey(quest)).isEqualTo("minecraft:oak_log");
    }

    @Test
    void iconKey_ShouldRepresentStructureDiscoveryWithAMap() {
        Quest quest = questWithObjectives(new StructureObjective("village", "Village", StructureType.VILLAGE, 1));

        assertThat(QuestIcons.iconKey(quest)).isEqualTo("minecraft:filled_map");
    }

    @Test
    void iconKey_ShouldRepresentAConcreteEnemyWithItsSpawnEgg() {
        Quest quest = questWithObjectives(new EntityKillObjective("zombie", "Zombie", EnemyKey.minecraft("zombie"), 1));

        assertThat(QuestIcons.iconKey(quest)).isEqualTo("minecraft:zombie_spawn_egg");
        assertThat(QuestIcons.fallbackKey(QuestType.FIGHTING)).isEqualTo("minecraft:iron_sword");
    }

    @Test
    void iconKey_ShouldUseTheTypeForQuestsWithoutObjectives() {
        assertThat(QuestIcons.iconKey(Quest.builder().questType(QuestType.EXPLORATION).build()))
                .isEqualTo("minecraft:compass");
        assertThat(QuestIcons.iconKey(Quest.builder().build())).isEqualTo("minecraft:book");
    }

    private static Quest questWithObjectives(Objective... objectives) {
        return Quest.builder().objectives(List.of(objectives)).build();
    }
}
