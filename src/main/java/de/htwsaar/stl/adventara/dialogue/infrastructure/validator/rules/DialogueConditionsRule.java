package de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueChoiceConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConditionConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueNodeConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.QuestStatusDefinitionConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.SkillStatusDefinitionConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.DialogueValidationResult;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import org.apache.commons.lang3.EnumUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class DialogueConditionsRule implements DialogueValidationRule {

    @Override
    public List<DialogueValidationResult> validate(DialogueValidationContext context) {
        DialogueConfig dialogue = context.dialogue();
        List<DialogueValidationResult> errors = new ArrayList<>();
        validateCondition(dialogue, "condition", dialogue.getCondition(), context.quests(), errors);

        if (dialogue.getNodes() != null) {
            for (Map.Entry<String, DialogueNodeConfig> entry : dialogue.getNodes().entrySet()) {
                DialogueNodeConfig node = entry.getValue();
                if (node == null || node.getChoices() == null) {
                    continue;
                }
                for (int index = 0; index < node.getChoices().size(); index++) {
                    DialogueChoiceConfig choice = node.getChoices().get(index);
                    if (choice != null) {
                        String location = "node " + entry.getKey() + ", choice " + (index + 1) + ", condition";
                        validateCondition(dialogue, location, choice.getCondition(), context.quests(), errors);
                    }
                }
            }
        }

        return errors;
    }

    private void validateCondition(
            DialogueConfig dialogue,
            String location,
            DialogueConditionConfig condition,
            Set<String> questIds,
            List<DialogueValidationResult> errors
    ) {
        if (condition == null) {
            return;
        }

        List<QuestStatusDefinitionConfig> quests = condition.getQuests();
        List<SkillStatusDefinitionConfig> skills = condition.getSkills();
        if ((quests == null || quests.isEmpty()) && (skills == null || skills.isEmpty())) {
            errors.add(error(dialogue, location + ": at least one quest or skill is required"));
            return;
        }

        validateQuests(dialogue, location, quests, questIds, errors);
        validateSkills(dialogue, location, skills, errors);
    }

    private void validateQuests(
            DialogueConfig dialogue,
            String location,
            List<QuestStatusDefinitionConfig> quests,
            Set<String> questIds,
            List<DialogueValidationResult> errors
    ) {
        if (quests == null) {
            return;
        }

        Set<String> seenIds = new HashSet<>();
        for (int index = 0; index < quests.size(); index++) {
            String path = location + ".quests[" + (index + 1) + "]";
            QuestStatusDefinitionConfig quest = quests.get(index);
            if (quest == null) {
                errors.add(error(dialogue, path + ": definition must not be null"));
                continue;
            }
            if (StringUtils.isBlank(quest.getId())) {
                errors.add(error(dialogue, path + ".id must not be blank"));
            } else {
                if (!questIds.contains(quest.getId())) {
                    errors.add(error(dialogue, path + ".id does not exist: " + quest.getId()));
                }
                if (!seenIds.add(quest.getId())) {
                    errors.add(error(dialogue, path + ".id is duplicated: " + quest.getId()));
                }
            }
            if (StringUtils.isBlank(quest.getStatus())) {
                errors.add(error(dialogue, path + ".status must not be blank"));
            } else if (!EnumUtils.isValidEnum(QuestStatus.class, quest.getStatus())) {
                errors.add(error(dialogue, path + ".status is unknown: " + quest.getStatus()));
            }
        }
    }

    private void validateSkills(
            DialogueConfig dialogue,
            String location,
            List<SkillStatusDefinitionConfig> skills,
            List<DialogueValidationResult> errors
    ) {
        if (skills == null) {
            return;
        }

        Set<String> seenTypes = new HashSet<>();
        for (int index = 0; index < skills.size(); index++) {
            String path = location + ".skills[" + (index + 1) + "]";
            SkillStatusDefinitionConfig skill = skills.get(index);
            if (skill == null) {
                errors.add(error(dialogue, path + ": definition must not be null"));
                continue;
            }
            if (StringUtils.isBlank(skill.getType())) {
                errors.add(error(dialogue, path + ".type must not be blank"));
            } else {
                if (!EnumUtils.isValidEnum(SkillType.class, skill.getType())) {
                    errors.add(error(dialogue, path + ".type is unknown: " + skill.getType()));
                }
                if (!seenTypes.add(skill.getType())) {
                    errors.add(error(dialogue, path + ".type is duplicated: " + skill.getType()));
                }
            }
            if (skill.getLevel() <= 0) {
                errors.add(error(dialogue, path + ".level must be positive"));
            }
        }
    }

    private DialogueValidationResult error(DialogueConfig dialogue, String message) {
        return new DialogueValidationResult(dialogue.getId(), message);
    }
}
