package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestIconsTest {

    @Nested
    class IconKey {

        @Test
        void usesTheFirstObjectiveInDefinitionOrder() {
            // Arrange
            Quest quest = questWithObjectives(
                    new BlockTagObjective(ObjectiveKey.of("logs"), "Logs", BlockTagKey.minecraft("logs"), 1),
                    new EntityKillObjective(ObjectiveKey.of("zombie"), "Zombie", EnemyKey.minecraft("zombie"), 1));

            // Act
            String iconKey = QuestIcons.iconKey(quest);

            // Assert
            assertThat(iconKey).isEqualTo("minecraft:oak_log");
        }

        @Test
        void representsStructureDiscoveryWithAMap() {
            // Arrange
            Quest quest = questWithObjectives(new StructureObjective(ObjectiveKey.of("village"), "Village", StructureType.VILLAGE, 1));

            // Act
            String iconKey = QuestIcons.iconKey(quest);

            // Assert
            assertThat(iconKey).isEqualTo("minecraft:filled_map");
        }

        @Test
        void representsVisitLocationWithACompass() {
            // Arrange
            Quest quest = questWithObjectives(new VisitLocationObjective(
                    ObjectiveKey.of("tower"), "Watchtower",
                    new QuestArea("world", 10, 20, 12, Optional.of("Old Watchtower"))));

            // Act
            String iconKey = QuestIcons.iconKey(quest);

            // Assert
            assertThat(iconKey).isEqualTo("minecraft:compass");
        }

        @Test
        void representsTalkToNpcWithAWritableBook() {
            // Arrange
            Quest quest = questWithObjectives(new TalkToNpcObjective(
                    ObjectiveKey.of("warn_bram"), "Warn Bram", NpcId.of("miner")));

            // Act
            String iconKey = QuestIcons.iconKey(quest);

            // Assert
            assertThat(iconKey).isEqualTo("minecraft:writable_book");
        }

        @Test
        void representsAConcreteEnemyWithItsSpawnEgg() {
            // Arrange
            Quest quest = questWithObjectives(new EntityKillObjective(ObjectiveKey.of("zombie"), "Zombie", EnemyKey.minecraft("zombie"), 1));

            // Act
            String iconKey = QuestIcons.iconKey(quest);
            String fallbackKey = QuestIcons.fallbackKey(QuestType.FIGHTING);

            // Assert
            assertThat(iconKey).isEqualTo("minecraft:zombie_spawn_egg");
            assertThat(fallbackKey).isEqualTo("minecraft:iron_sword");
        }

        @Test
        void representsEncounterCompletionWithASword() {
            // Arrange
            Quest quest = questWithObjectives(new EncounterObjective(
                    ObjectiveKey.of("win"), "Win the Battle", EncounterId.of("morwens_end")));

            // Act
            String iconKey = QuestIcons.iconKey(quest);

            // Assert
            assertThat(iconKey).isEqualTo("minecraft:iron_sword");
        }

        @Test
        void representsACraftedItemWithItsItemKey() {
            // Arrange
            Quest quest = questWithObjectives(new CraftItemObjective(
                    ObjectiveKey.of("pickaxes"), "Pickaxes", new ItemKey("minecraft:iron_pickaxe"), 3));

            // Act
            String iconKey = QuestIcons.iconKey(quest);

            // Assert
            assertThat(iconKey).isEqualTo("minecraft:iron_pickaxe");
        }

        @Test
        void usesTheTypeForQuestsWithoutObjectives() {
            // Act
            String explorationIcon = QuestIcons.iconKey(Quest.builder().questType(QuestType.EXPLORATION).build());
            String defaultIcon = QuestIcons.iconKey(Quest.builder().build());

            // Assert
            assertThat(explorationIcon).isEqualTo("minecraft:compass");
            assertThat(defaultIcon).isEqualTo("minecraft:book");
        }
    }

    private static Quest questWithObjectives(Objective... objectives) {
        return Quest.builder().objectives(List.of(objectives)).build();
    }
}
