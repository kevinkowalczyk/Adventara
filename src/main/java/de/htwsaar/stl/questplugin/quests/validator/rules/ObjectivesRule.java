package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ObjectivesRule extends AbstractQuestValidationRule {
    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();
        List<Objective> objectives = quest.getObjectives();
        check(errors, objectives.isEmpty(), quest.getName(), "Quest has no objectives!");
        for (Objective objective : quest.getObjectives()) {
            check(errors, objective.getTitle().isEmpty(), quest.getName(), "Objective \"\" has no title");
            check(errors, objective.getTarget() == null, quest.getName(), "Objective \"" + objective.getTitle() + "\" has no target");
            check(errors, objective.getAmount() < 1, quest.getName(), "Objective \"" + objective.getTitle() + "\" has amount < 1");
        }
        return errors;
    }
}
