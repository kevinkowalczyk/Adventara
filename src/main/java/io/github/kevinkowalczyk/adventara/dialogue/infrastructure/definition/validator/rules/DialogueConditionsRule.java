package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConditionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.EncounterStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.QuestStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.SkillStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Validates the conditions of a dialogue and of its choices. */
@Component
public class DialogueConditionsRule implements DialogueValidationRule {

    @Override
    public void validate(DialogueValidationContext context, ConfigProblems problems) {
        validateCondition("condition", context.dialogue().getCondition(), context, problems);
        context.eachChoice(problems, (path, choice) ->
                validateCondition(path + ".condition", choice.getCondition(), context, problems));
    }

    private static void validateCondition(String path, DialogueConditionConfig condition,
            DialogueValidationContext context, ConfigProblems problems) {
        if (condition == null) {
            return;
        }
        if (isEmpty(condition.getQuests()) && isEmpty(condition.getSkills()) && isEmpty(condition.getEncounters())) {
            problems.add(path, "needs at least one quest, skill or encounter");
            return;
        }
        validateQuests(path + ".quests", condition.getQuests(), context.quests(), problems);
        validateSkills(path + ".skills", condition.getSkills(), problems);
        validateEncounters(path + ".encounters", condition.getEncounters(), context.encounters(), problems);
    }

    private static void validateQuests(String path, List<QuestStatusDefinitionConfig> quests,
            Set<String> knownQuests, ConfigProblems problems) {
        Set<String> seen = new HashSet<>();
        problems.each(path, quests, (where, quest) -> {
            validateId(where + ".id", quest.getId(), knownQuests, seen, problems);
            validateQuestStatuses(where, quest, problems);
        });
    }

    /** Requires exactly one of {@code status} and a non-empty {@code statuses} list. */
    private static void validateQuestStatuses(String path, QuestStatusDefinitionConfig quest, ConfigProblems problems) {
        if (quest.getStatuses() == null) {
            problems.constant(path + ".status", QuestStatus.class, quest.getStatus());
        } else if (quest.getStatus() != null) {
            problems.add(path, "must not have both status and statuses");
        } else {
            problems.eachRequired(path + ".statuses", quest.getStatuses(), (where, status) ->
                    problems.constant(where, QuestStatus.class, status));
        }
    }

    private static void validateSkills(
            String path, List<SkillStatusDefinitionConfig> skills, ConfigProblems problems) {
        Set<String> seen = new HashSet<>();
        problems.each(path, skills, (where, skill) -> {
            if (problems.constant(where + ".type", SkillType.class, skill.getType()) != null) {
                problems.check(seen.add(skill.getType()), where + ".type",
                        "is used more than once: " + skill.getType());
            }
            problems.required(where + ".level", skill.getLevel(), "must be positive", level -> level > 0);
        });
    }

    private static void validateEncounters(String path, List<EncounterStatusDefinitionConfig> encounters,
            Set<String> knownEncounters, ConfigProblems problems) {
        Set<String> seen = new HashSet<>();
        problems.each(path, encounters, (where, encounter) -> {
            validateId(where + ".id", encounter.getId(), knownEncounters, seen, problems);
            problems.constant(where + ".status", EncounterStatus.class, encounter.getStatus());
        });
    }

    private static void validateId(
            String path, String id, Set<String> known, Set<String> seen, ConfigProblems problems) {
        if (problems.notBlank(path, id)) {
            problems.check(known.contains(id), path, "does not exist: " + id);
            problems.check(seen.add(id), path, "is used more than once: " + id);
        }
    }

    private static boolean isEmpty(List<?> values) {
        return values == null || values.isEmpty();
    }
}
