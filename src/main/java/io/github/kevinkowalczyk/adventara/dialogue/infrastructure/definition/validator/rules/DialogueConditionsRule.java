package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConditionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueNodeConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.EncounterStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.QuestStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.SkillStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidationResult;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.EnumUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

@Component
public class DialogueConditionsRule implements DialogueValidationRule {

    @Override
    public List<DialogueValidationResult> validate(DialogueValidationContext context) {
        DialogueConfig dialogue = context.dialogue();
        List<DialogueValidationResult> errors = new ArrayList<>();
        validateCondition(dialogue, "condition", dialogue.getCondition(), context, errors);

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
                        validateCondition(dialogue, location, choice.getCondition(), context, errors);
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
            DialogueValidationContext context,
            List<DialogueValidationResult> errors
    ) {
        if (condition == null) {
            return;
        }

        List<QuestStatusDefinitionConfig> quests = condition.getQuests();
        List<SkillStatusDefinitionConfig> skills = condition.getSkills();
        List<EncounterStatusDefinitionConfig> encounters = condition.getEncounters();
        if ((quests == null || quests.isEmpty()) && (skills == null || skills.isEmpty())
                && (encounters == null || encounters.isEmpty())) {
            errors.add(error(dialogue, location + ": at least one quest, skill or encounter is required"));
            return;
        }

        validateQuests(dialogue, location, quests, context.quests(), errors);
        validateSkills(dialogue, location, skills, errors);
        validateEncounters(dialogue, location, encounters, context.encounters(), errors);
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
            validateQuestStatuses(dialogue, path, quest, errors);
        }
    }

    /** Requires exactly one of {@code status} and a non-empty {@code statuses} list. */
    private void validateQuestStatuses(
            DialogueConfig dialogue,
            String path,
            QuestStatusDefinitionConfig quest,
            List<DialogueValidationResult> errors
    ) {
        if (quest.getStatuses() != null) {
            if (quest.getStatus() != null) {
                errors.add(error(dialogue, path + ": use either status or statuses, not both"));
                return;
            }
            if (quest.getStatuses().isEmpty()) {
                errors.add(error(dialogue, path + ".statuses must not be empty"));
                return;
            }
            for (String status : quest.getStatuses()) {
                if (StringUtils.isBlank(status) || !EnumUtils.isValidEnum(QuestStatus.class, status)) {
                    errors.add(error(dialogue, path + ".statuses contains an unknown status: " + status));
                }
            }
            return;
        }
        if (StringUtils.isBlank(quest.getStatus())) {
            errors.add(error(dialogue, path + ".status must not be blank"));
        } else if (!EnumUtils.isValidEnum(QuestStatus.class, quest.getStatus())) {
            errors.add(error(dialogue, path + ".status is unknown: " + quest.getStatus()));
        }
    }

    /** Checks encounter references and result names before typed conditions are mapped. */
    private void validateEncounters(
            DialogueConfig dialogue,
            String location,
            List<EncounterStatusDefinitionConfig> encounters,
            Set<String> encounterIds,
            List<DialogueValidationResult> errors
    ) {
        if (encounters == null) {
            return;
        }

        Set<String> seenIds = new HashSet<>();
        for (int index = 0; index < encounters.size(); index++) {
            String path = location + ".encounters[" + (index + 1) + "]";
            EncounterStatusDefinitionConfig encounter = encounters.get(index);
            if (encounter == null) {
                errors.add(error(dialogue, path + ": definition must not be null"));
                continue;
            }
            if (StringUtils.isBlank(encounter.getId())) {
                errors.add(error(dialogue, path + ".id must not be blank"));
            } else {
                if (!encounterIds.contains(encounter.getId())) {
                    errors.add(error(dialogue, path + ".id does not exist: " + encounter.getId()));
                }
                if (!seenIds.add(encounter.getId())) {
                    errors.add(error(dialogue, path + ".id is duplicated: " + encounter.getId()));
                }
            }
            if (StringUtils.isBlank(encounter.getStatus())) {
                errors.add(error(dialogue, path + ".status must not be blank"));
            } else if (!EnumUtils.isValidEnum(EncounterStatus.class, encounter.getStatus())) {
                errors.add(error(dialogue, path + ".status is unknown: " + encounter.getStatus()));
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
