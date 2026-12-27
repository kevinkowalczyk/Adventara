package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import java.util.Map;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.DeliveryNpcRule;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DeliveryNpcRuleTest {

    private final DeliveryNpcRule rule = new DeliveryNpcRule();

    @Nested
    class Validate {

        @Test
        void acceptsADeliveryToAConfiguredNpc() {
            // Act
            List<String> errors = validate(objective(ObjectiveType.DELIVERY, "miner"), Set.of("miner"));

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void rejectsADeliveryToAnUnknownNpc() {
            // Act
            List<String> withOtherNpcs = validate(objective(ObjectiveType.DELIVERY, "ghost"), Set.of("miner"));
            List<String> withoutNpcs = validate(objective(ObjectiveType.DELIVERY, "ghost"), Set.of());

            // Assert
            assertThat(withOtherNpcs).containsExactly("'objectives.bring_ore.npc' does not exist: ghost");
            assertThat(withoutNpcs).isEqualTo(withOtherNpcs);
        }

        @Test
        void leavesMissingNpcsAndOtherObjectivesToTheirRules() {
            // Act
            List<String> withoutNpc = validate(objective(ObjectiveType.DELIVERY, " "), Set.of());
            List<String> noDelivery = validate(objective(ObjectiveType.ENTITY_KILL, "ghost"), Set.of());

            // Assert
            assertThat(withoutNpc).isEmpty();
            assertThat(noDelivery).isEmpty();
        }
    }

    private List<String> validate(ObjectiveConfig objective, Set<String> npcIds) {
        QuestConfig quest = new QuestConfig();
        quest.setName("Ore for the Forge");
        quest.setObjectives(Map.of("bring_ore", objective));
        ConfigProblems problems = new ConfigProblems();
        rule.validate(new QuestValidationContext(quest, List.of(quest), Set.of(), npcIds, Set.of(), Set.of()), problems);
        return problems.lines();
    }

    private static ObjectiveConfig objective(ObjectiveType type, String npc) {
        ObjectiveConfig objective = new ObjectiveConfig();
        objective.setType(type);
        objective.setNpc(npc);
        return objective;
    }
}
