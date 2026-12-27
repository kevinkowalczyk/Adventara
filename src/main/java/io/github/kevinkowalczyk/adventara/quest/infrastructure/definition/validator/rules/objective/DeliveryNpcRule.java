package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * A delivery or {@code TALK_TO_NPC} objective must refer to a configured NPC. {@link ObjectivesRule}
 * reports missing NPC IDs.
 */
@Component
public class DeliveryNpcRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.eachEntry("objectives", context.quest().getObjectives(), (path, key, objective) -> {
            String npc = objective.getNpc();
            ObjectiveType type = objective.getType();
            if ((type == ObjectiveType.DELIVERY || type == ObjectiveType.TALK_TO_NPC)
                    && StringUtils.isNotBlank(npc)) {
                problems.check(context.npcIds().contains(npc), path + ".npc", "does not exist: " + npc);
            }
        });
    }
}
