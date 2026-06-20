package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import org.springframework.stereotype.Component;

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

        for (String requiredQuest : quest.getRequiredQuests()) {
            check(errors, requiredQuest == null || requiredQuest.isEmpty(), quest.getName(),"The quest has a null or empty required quest");
            check(errors, !knownNames.contains(requiredQuest), quest.getName(),"Required quest \"" + requiredQuest + "\" does not exist");
        }
        return errors;
    }
}