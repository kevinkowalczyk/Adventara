package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import java.util.LinkedHashMap;
import java.util.Map;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ObjectivesUniqueTargetRuleTest {

    private static final String QUEST_NAME = "TestQuest";

    private final ObjectivesUniqueTargetRule rule =
            new ObjectivesUniqueTargetRule();

    private QuestConfig quest;

    @BeforeEach
    void setUp() {
        quest = new QuestConfig();
        quest.setName(QUEST_NAME);
        quest.setObjectives(new LinkedHashMap<>());
    }

    @Nested
    class MissingObjectives {

        @Test
        void returnsNoErrorsForNullObjectives() {
            // Arrange
            quest.setObjectives(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsNoErrorsForEmptyObjectives() {
            // Arrange
            quest.setObjectives(Map.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class UniqueTargets {

        @Test
        void returnsNoErrorsForUniqueTargets() {
            // Arrange
            quest.setObjectives(numbered(
                    objective("Kill Spiders", "minecraft:spider"),
                    objective("Kill Goblins", "minecraft:zombie")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsAnErrorForEachDuplicateObjective() {
            // Arrange
            quest.setObjectives(numbered(
                    objective("Kill Spiders", "minecraft:spider"),
                    objective("Kill More Spiders", "minecraft:spider")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.objective_1.target' is used by more than one objective: minecraft:spider",
                    "'objectives.objective_2.target' is used by more than one objective: minecraft:spider");
        }

        @Test
        void returnsAllErrorsForMultipleDuplicateTargets() {
            // Arrange
            quest.setObjectives(numbered(
                    objective("Spider 1", "minecraft:spider"),
                    objective("Spider 2", "minecraft:spider"),
                    objective("Goblin 1", "minecraft:zombie"),
                    objective("Goblin 2", "minecraft:zombie")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'objectives.objective_1.target' is used by more than one objective: minecraft:spider",
                    "'objectives.objective_2.target' is used by more than one objective: minecraft:spider",
                    "'objectives.objective_3.target' is used by more than one objective: minecraft:zombie",
                    "'objectives.objective_4.target' is used by more than one objective: minecraft:zombie");
        }
    }

    @Nested
    class NullTargets {

        @Test
        void ignoresTwoNullTargets() {
            // Arrange
            quest.setObjectives(numbered(
                    objective("Objective 1", null),
                    objective("Objective 2", null)
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void ignoresASingleNullTarget() {
            // Arrange
            quest.setObjectives(numbered(
                    objective("Objective 1", null),
                    objective("Objective 2", "minecraft:spider")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class Namespaces {

        @Test
        void treatsAnOmittedMinecraftNamespaceAsTheSameTarget() {
            // Arrange
            quest.setObjectives(numbered(
                    objective("Kill Spiders", "spider"),
                    objective("Kill More Spiders", "minecraft:spider")
            ));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.objective_1.target' is used by more than one objective: minecraft:spider",
                    "'objectives.objective_2.target' is used by more than one objective: minecraft:spider");
        }
    }

    @Nested
    class DeliveryObjectives {

        @Test
        void ignoreDeliveryTargetsWhenCountingUnrestrictedObjectives() {
            // Arrange
            ObjectiveConfig delivery = objective("Delivery", "minecraft:zombie");
            delivery.setType(ObjectiveType.DELIVERY);
            quest.setObjectives(numbered(delivery, objective("Kill", "minecraft:zombie")));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class EncounterObjectives {

        @Test
        void reportsDuplicateEncounterIds() {
            // Arrange
            ObjectiveConfig first = encounter("Win first", "morwens_end");
            ObjectiveConfig second = encounter("Win again", "morwens_end");
            quest.setObjectives(numbered(first, second));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.objective_1.encounter' is used by more than one objective: morwens_end",
                    "'objectives.objective_2.encounter' is used by more than one objective: morwens_end");
        }

        @Test
        void acceptsDistinctEncounterIds() {
            // Arrange
            quest.setObjectives(numbered(
                    encounter("Win first", "morwens_end"),
                    encounter("Win second", "farmer_rescue")));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        private ObjectiveConfig encounter(String title, String encounterId) {
            ObjectiveConfig objective = new ObjectiveConfig();
            objective.setTitle(title);
            objective.setType(ObjectiveType.COMPLETE_ENCOUNTER);
            objective.setEncounter(encounterId);
            objective.setAmount(1);
            return objective;
        }
    }

    @Nested
    class VisitLocationObjectives {

        @Test
        void reportsDuplicateAreas() {
            // Arrange
            quest.setObjectives(numbered(
                    visit("Scout once", "old_watchtower"),
                    visit("Scout again", "old_watchtower")));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.objective_1.area' is used by more than one objective: old_watchtower",
                    "'objectives.objective_2.area' is used by more than one objective: old_watchtower");
        }

        @Test
        void acceptsDistinctAreasAndRepeatedKillAreas() {
            // Arrange
            ObjectiveConfig killOne = objective("Kill north", "minecraft:zombie");
            killOne.setArea("north_road");
            ObjectiveConfig killTwo = objective("Kill north again", "minecraft:zombie");
            killTwo.setArea("north_road");
            quest.setObjectives(numbered(
                    visit("Watchtower", "old_watchtower"),
                    visit("Ruins", "ruins"),
                    killOne,
                    killTwo));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        private ObjectiveConfig visit(String title, String area) {
            ObjectiveConfig objective = new ObjectiveConfig();
            objective.setTitle(title);
            objective.setType(ObjectiveType.VISIT_LOCATION);
            objective.setArea(area);
            objective.setAmount(1);
            return objective;
        }
    }

    @Nested
    class TalkToNpcObjectives {

        @Test
        void reportsDuplicateNpcs() {
            // Arrange
            quest.setObjectives(numbered(
                    talk("Warn Bram", "miner"),
                    talk("Warn Bram again", "miner")));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'objectives.objective_1.npc' is used by more than one objective: miner",
                    "'objectives.objective_2.npc' is used by more than one objective: miner");
        }

        @Test
        void acceptsDistinctNpcsAndMultipleDeliveriesToTheSameNpc() {
            // Arrange
            quest.setObjectives(numbered(
                    talk("Warn Bram", "miner"),
                    talk("Warn Elin", "farmer"),
                    delivery("Deliver oak", "miner", "oak_log"),
                    delivery("Deliver iron", "miner", "iron_ingot")));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        private ObjectiveConfig talk(String title, String npc) {
            ObjectiveConfig objective = new ObjectiveConfig();
            objective.setTitle(title);
            objective.setType(ObjectiveType.TALK_TO_NPC);
            objective.setNpc(npc);
            objective.setAmount(1);
            return objective;
        }

        private ObjectiveConfig delivery(String title, String npc, String item) {
            ObjectiveConfig objective = new ObjectiveConfig();
            objective.setTitle(title);
            objective.setType(ObjectiveType.DELIVERY);
            objective.setNpc(npc);
            objective.setItem(item);
            objective.setAmount(1);
            return objective;
        }
    }

    private static Map<String, ObjectiveConfig> numbered(ObjectiveConfig... objectives) {
        Map<String, ObjectiveConfig> numbered = new LinkedHashMap<>();
        for (ObjectiveConfig objective : objectives) {
            numbered.put("objective_" + (numbered.size() + 1), objective);
        }
        return numbered;
    }

    private ObjectiveConfig objective(
            String title,
            String target) {

        ObjectiveConfig objective = new ObjectiveConfig();
        objective.setTitle(title);
        objective.setType(ObjectiveType.ENTITY_KILL);
        objective.setTarget(target);
        objective.setAmount(1);
        return objective;
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(createContext(), problems);
        return problems.lines();
    }

    private QuestValidationContext createContext() {
        return new QuestValidationContext(
                quest,
                List.of(quest),
                Set.of(QUEST_NAME),
                Set.of(), Set.of(), Set.of()
        );
    }
}
