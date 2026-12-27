package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueNodeConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

@Component
public class DialogueNodesRule implements DialogueValidationRule {

    @Override
    public void validate(DialogueValidationContext context, ConfigProblems problems) {
        Map<String, DialogueNodeConfig> nodes = context.dialogue().getNodes();
        if (nodes == null) {
            return;
        }
        nodes.forEach((key, node) -> {
            String path = "nodes." + key;
            problems.check(StringUtils.isNotBlank(key), "nodes", "must not have a blank key");
            if (node == null) {
                problems.add(path, "must not be empty");
                return;
            }
            problems.notBlank(path + ".text", node.getText());
            problems.check(node.getChoices() != null, path + ".choices", "must be a list");
        });
        context.eachChoice(problems, (path, choice) -> validateChoice(path, choice, context, problems));
    }

    private static void validateChoice(
            String path, DialogueChoiceConfig choice, DialogueValidationContext context, ConfigProblems problems) {
        problems.notBlank(path + ".text", choice.getText());

        String next = choice.getNext();
        problems.check((next == null) != (choice.getAction() == null), path, "needs exactly one of next or action");
        if (next != null && problems.notBlank(path + ".next", next)) {
            problems.check(context.dialogue().getNodes().containsKey(next), path + ".next",
                    "is no node of this dialogue: " + next);
        }
        if (choice.getAction() != null) {
            problems.constant(path + ".action", DialogueAction.class, choice.getAction());
        }

        String quest = choice.getQuest();
        boolean acceptsQuest = DialogueAction.ACCEPT_QUEST.name().equals(choice.getAction());
        if (quest == null) {
            problems.check(!acceptsQuest, path + ".quest", "is required for ACCEPT_QUEST");
            return;
        }
        if (problems.notBlank(path + ".quest", quest)) {
            problems.check(context.quests().contains(quest), path + ".quest", "does not exist: " + quest);
        }
        problems.check(acceptsQuest, path + ".quest", "is only allowed for ACCEPT_QUEST");
    }
}
