package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

@Component
public class ObjectivesUniqueTitleRule extends AbstractQuestValidationRule {

    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();

        List<Objective> objectives = quest.getObjectives();
        if (CollectionUtils.isEmpty(objectives)) {
            return errors;
        }
        for (Objective objective : objectives) {
            String title = objective.getTitle();
            if (StringUtils.isEmpty(title)) {
                continue;
            }
            long occurrences = objectives.stream()
                    .filter(o -> Strings.CS.equals(o.getTitle(), title))
                    .count();
            check(errors, occurrences != 1, quest.getName(), "Objective \"" + title + "\" has no unique title");
        }
        return errors;
    }
}