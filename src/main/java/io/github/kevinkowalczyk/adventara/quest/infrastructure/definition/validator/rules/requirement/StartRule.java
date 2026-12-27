package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.StartConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.StartType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** {@code start.type: NPC} needs an existing NPC; the other types must not name one. */
@Component
public class StartRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        StartConfig start = context.quest().getStart();
        if (start == null) {
            return;
        }
        StartType type = start.getType() == null ? StartType.JOURNAL : start.getType();
        String npc = start.getNpc();
        if (type != StartType.NPC) {
            problems.check(npc == null, "start.npc", "must not be set for " + type);
        } else if (problems.notBlank("start.npc", npc)) {
            problems.check(context.npcIds().contains(npc), "start.npc", "does not exist: " + npc);
        }
    }
}
