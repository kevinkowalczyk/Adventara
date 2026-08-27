package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class RequirementValidationRule extends AbstractQuestValidationRule {

    @Override
    public List<QuestValidationError> validate(Quest quest, List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();

        List<Requirement> requirements = quest.getRequirements();
        if (requirements == null || requirements.isEmpty()) {
            return errors;
        }

        Set<String> knownNames = allQuests.stream()
                .map(Quest::getName)
                .collect(Collectors.toSet());

        Set<SkillType> knownSkills = EnumSet.allOf(SkillType.class);

        for (Requirement requirement : requirements) {
            boolean hasQuest = requirement.getQuest() != null;
            boolean hasSkill = requirement.getSkill() != null;

            if (hasQuest) {
                check(errors, StringUtils.isEmpty(requirement.getQuest()), quest.getName(),
                        "The quest has a null or empty required quest");
                check(errors, !knownNames.contains(requirement.getQuest()), quest.getName(),
                        "Required quest \"" + requirement.getQuest() + "\" does not exist");
            }

            if (hasSkill) {
                check(errors, !knownSkills.contains(requirement.getSkill()), quest.getName(),
                        "Required skill does not exist: " + requirement.getSkill());
                check(errors, requirement.getLevel() <= 0, quest.getName(),
                        "Required skill level must be greater than 0");
            }
        }

        return errors;
    }
}