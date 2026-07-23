package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SimpleFieldsRule extends AbstractQuestValidationRule {
    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List <QuestValidationError> errors = new ArrayList<>();
        check(errors, StringUtils.isEmpty(quest.getName()), quest.getName(), "Quest name is empty!");
        check(errors, StringUtils.isEmpty(quest.getDescription()), quest.getName(), "Quest description is empty");
        check(errors, quest.getQuestType() == null, quest.getName(), "Quest has no type!");
        return errors;
    }
}
