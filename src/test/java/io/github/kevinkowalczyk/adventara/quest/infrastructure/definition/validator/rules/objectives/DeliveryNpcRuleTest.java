package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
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
            List<ValidationResult> errors = validate(objective(ObjectiveType.DELIVERY, "miner"), Set.of("miner"));

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void rejectsADeliveryToAnUnknownNpc() {
            // Act
            List<ValidationResult> withOtherNpcs = validate(objective(ObjectiveType.DELIVERY, "ghost"), Set.of("miner"));
            List<ValidationResult> withoutNpcs = validate(objective(ObjectiveType.DELIVERY, "ghost"), Set.of());

            // Assert
            assertThat(withOtherNpcs).singleElement().extracting(ValidationResult::message).asString()
                    .contains("bring_ore").contains("ghost");
            assertThat(withoutNpcs).isEqualTo(withOtherNpcs);
        }

        @Test
        void leavesMissingNpcsAndOtherObjectivesToTheirRules() {
            // Act
            List<ValidationResult> withoutNpc = validate(objective(ObjectiveType.DELIVERY, " "), Set.of());
            List<ValidationResult> noDelivery = validate(objective(ObjectiveType.ENTITY_KILL, "ghost"), Set.of());

            // Assert
            assertThat(withoutNpc).isEmpty();
            assertThat(noDelivery).isEmpty();
        }
    }

    private List<ValidationResult> validate(ObjectiveConfig objective, Set<String> npcIds) {
        QuestConfig quest = new QuestConfig();
        quest.setName("Ore for the Forge");
        quest.setObjectives(List.of(objective));
        return rule.validate(new QuestValidationContext(quest, List.of(quest), Set.of(), npcIds, Set.of()));
    }

    private static ObjectiveConfig objective(ObjectiveType type, String npc) {
        ObjectiveConfig objective = new ObjectiveConfig();
        objective.setKey("bring_ore");
        objective.setType(type);
        objective.setNpc(npc);
        return objective;
    }
}
