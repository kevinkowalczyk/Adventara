package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UniqueNameRule extends AbstractQuestValidationRule {

    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();
        if (!StringUtils.isEmpty(quest.getName())) {
            String name = quest.getName();
            long occurrences = allQuests.stream()
                    .filter(q -> Strings.CS.equals(q.getName(),name))
                    .count();
            check(errors, occurrences != 1, quest.getName(), "Quest has no unique name");
        }
        return errors;
    }
}