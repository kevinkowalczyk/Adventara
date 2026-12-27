package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.EncounterObjectiveRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterObjectiveRuleTest {

    @Nested
    class Validate {

        @Test
        void acceptsAKnownEncounterId() {
            // Act
            List<String> errors = validate("morwens_end", ObjectiveType.COMPLETE_ENCOUNTER, Set.of("morwens_end"));

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void rejectsAnUnknownEncounterIdWithQuestAndObjectivePath() {
            // Act
            List<String> errors = validate("unknown_fight", ObjectiveType.COMPLETE_ENCOUNTER, Set.of("morwens_end"));

            // Assert
            assertThat(errors).containsExactly(
                    "c4_morwens_end: 'objectives.win_the_fight.encounter' does not exist: unknown_fight");
        }

        @Test
        void rejectsAnEncounterIdWhenCatalogIsEmpty() {
            // Act
            List<String> errors = validate("morwens_end", ObjectiveType.COMPLETE_ENCOUNTER, Set.of());

            // Assert
            assertThat(errors).containsExactly(
                    "c4_morwens_end: 'objectives.win_the_fight.encounter' does not exist: morwens_end");
        }

        @Test
        void leavesBlankEncounterAndOtherTypesToObjectivesRule() {
            // Act
            List<String> blank = validate("   ", ObjectiveType.COMPLETE_ENCOUNTER, Set.of());
            List<String> otherType = validate("unknown_fight", ObjectiveType.ENTITY_KILL, Set.of());

            // Assert
            assertThat(blank).isEmpty();
            assertThat(otherType).isEmpty();
        }
    }

    private static List<String> validate(String encounter, ObjectiveType type, Set<String> knownEncounters) {
        Set<EncounterId> ids = knownEncounters.stream()
                .map(EncounterId::of)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        EncounterObjectiveRule rule = new EncounterObjectiveRule(() -> ids);

        ObjectiveConfig objective = new ObjectiveConfig();
        objective.setTitle("Win the Battle at the Ruins");
        objective.setType(type);
        objective.setEncounter(encounter);

        QuestConfig quest = new QuestConfig();
        quest.setId("c4_morwens_end");
        quest.setObjectives(Map.of("win_the_fight", objective));

        ConfigProblems problems = new ConfigProblems();
        rule.validate(
                new QuestValidationContext(quest, List.of(quest), Set.of(), Set.of(), Set.of(), Set.of()),
                problems.in(null, quest.getId()));
        return problems.lines();
    }
}
