package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SimpleFieldsRule extends AbstractQuestValidationRule {
    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List <QuestValidationError> errors = new ArrayList<>();
        check(errors, (quest.getName() == null || quest.getName().isEmpty()), quest.getName(), "Quest name is empty!");
        check(errors, (quest.getDescription() == null || quest.getDescription().isEmpty()), quest.getName(), "Quest description is empty");
        check(errors, quest.getQuestType() == null, quest.getName(), "Quest has no type!");
        return errors;
    }
}
