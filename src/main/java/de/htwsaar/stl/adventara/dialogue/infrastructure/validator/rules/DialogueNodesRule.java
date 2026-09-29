package de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.*;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.DialogueValidationResult;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class DialogueNodesRule implements DialogueValidationRule {

    @Override
    public List<DialogueValidationResult> validate(DialogueValidationContext context) {
        DialogueConfig dialogue = context.dialogue();
        List<DialogueValidationResult> errors = new ArrayList<>();

        if (dialogue.getNodes() == null) {
            return errors;
        }

        for (Map.Entry<String, DialogueNodeConfig> entry : dialogue.getNodes().entrySet()) {
            String nodeKey = entry.getKey();
            DialogueNodeConfig node = entry.getValue();

            if (StringUtils.isBlank(nodeKey)) {
                errors.add(error(dialogue, "node key must not be blank"));
            }
            if (node == null) {
                errors.add(error(dialogue, "node " + nodeKey + ": definition must not be null"));
                continue;
            }
            if (StringUtils.isBlank(node.getText())) {
                errors.add(error(dialogue, "node " + nodeKey + ": text must not be blank"));
            }
            if (node.getChoices() == null) {
                errors.add(error(dialogue, "node " + nodeKey + ": choices must not be null"));
                continue;
            }
            for (int index = 0; index < node.getChoices().size(); index++) {
                validateChoice(dialogue, nodeKey, index + 1, node.getChoices().get(index), errors, context.quests());
            }
        }

        return errors;
    }

    private void validateChoice(
            DialogueConfig dialogue,
            String nodeKey,
            int index,
            DialogueChoiceConfig choice,
            List<DialogueValidationResult> errors,
            Set<String> quests
    ) {
        String location = "node " + nodeKey + ", choice " + index + ": ";

        if (choice == null) {
            errors.add(error(dialogue, location + "definition must not be null"));
            return;
        }

        if (StringUtils.isBlank(choice.getText())) {
            errors.add(error(dialogue, location + "text must not be blank"));
        }

        boolean hasNext = choice.getNext() != null;
        boolean hasAction = choice.getAction() != null;
        boolean hasQuest = choice.getQuest() != null;

        if (hasNext && StringUtils.isBlank(choice.getNext())) {
            errors.add(error(dialogue, location + "next must not be blank"));
        }

        if (hasNext == hasAction) {
            errors.add(error(dialogue, location + "exactly one of next or action is required"));
        }

        if (hasNext && StringUtils.isNotBlank(choice.getNext())
                && !dialogue.getNodes().containsKey(choice.getNext())) {
            errors.add(error(dialogue, location + "next node does not exist: " + choice.getNext()));
        }

        if (hasQuest && StringUtils.isBlank(choice.getQuest())) {
            errors.add(error(dialogue, location + "quest must not be blank"));
        }

        if (hasQuest && StringUtils.isNotBlank(choice.getQuest()) && !quests.contains(choice.getQuest())) {
            errors.add(error(dialogue, location + "quest does not exist: " + choice.getQuest()));
        }

        if (choice.getAction() == DialogueAction.ACCEPT_QUEST && !hasQuest) {
            errors.add(error(dialogue, location + "quest is required for ACCEPT_QUEST"));
        }

        if (hasQuest && choice.getAction() != DialogueAction.ACCEPT_QUEST) {
            errors.add(error(dialogue, location + "quest is only allowed for ACCEPT_QUEST"));
        }

        validateCondition(dialogue, choice.getCondition(), errors, quests);
    }

    private void validateCondition(
            DialogueConfig dialogue,
            DialogueConditionConfig config,
            List<DialogueValidationResult> errors,
            Set<String> questIds
    ) {
        if (config == null) {
            return;
        }

        List<QuestStatusDefinitionConfig> quests = config.getQuests();
        List<SkillStatusDefinitionConfig> skills = config.getSkills();

        if (quests != null && !quests.isEmpty()) {
            quests.forEach(def -> {
                if (!questIds.contains(def.getId())) {
                    errors.add(error(dialogue, "quest " + def.getId() + " does not exist"));
                }
            });
        }
    }

    private DialogueValidationResult error(DialogueConfig dialogue, String message) {
        return new DialogueValidationResult(dialogue.getId(), message);
    }
}
