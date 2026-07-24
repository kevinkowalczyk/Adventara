package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

@Component
public class ObjectivesRule extends AbstractQuestValidationRule {
    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();
        List<Objective> objectives = quest.getObjectives();

        check(errors, CollectionUtils.isEmpty(objectives), quest.getName(), "Quest has no objectives!");
        if (!CollectionUtils.isEmpty(objectives)) {
            for (Objective objective : quest.getObjectives()) {
                check(errors, StringUtils.isEmpty(objective.getTitle()), quest.getName(), "Objective \"\" has no title");
                check(errors, objective.getTarget() == null, quest.getName(), "Objective \"" + objective.getTitle() + "\" has no target");
                check(errors, objective.getAmount() < 1, quest.getName(), "Objective \"" + objective.getTitle() + "\" has amount < 1");
            }
        }
        return errors;
    }
}