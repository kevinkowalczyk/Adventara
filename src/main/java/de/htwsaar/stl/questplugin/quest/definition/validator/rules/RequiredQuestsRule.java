package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RequiredQuestsRule extends AbstractQuestValidationRule {

    @Override
    public List<QuestValidationError> validate(Quest quest, List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();
        Set<String> knownNames = allQuests.stream().map(Quest::getName).collect(Collectors.toSet());

        List<String> requiredQuests = quest.getRequiredQuests();
        if (!CollectionUtils.isEmpty(requiredQuests)) {
            for (String requiredQuest : requiredQuests) {
                check(errors, StringUtils.isEmpty(requiredQuest), quest.getName(), "The quest has a null or empty required quest");
                check(errors, !knownNames.contains(requiredQuest), quest.getName(), "Required quest \"" + requiredQuest + "\" does not exist");
                check(errors, Strings.CS.equals(requiredQuest,quest.getName()), quest.getName(), "The quest requires its own completion to unlock");
            }
        }
        return errors;
    }
}