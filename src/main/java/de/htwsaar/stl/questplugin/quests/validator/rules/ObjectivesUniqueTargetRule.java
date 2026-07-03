package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

@Component
public class ObjectivesUniqueTargetRule extends AbstractQuestValidationRule {

    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();

        List<Objective> objectives = quest.getObjectives();
        if (CollectionUtils.isEmpty(objectives)) {
            return errors;
        }
        for (Objective objective : objectives) {
            QuestTargetType target = objective.getTarget();
            if (target == null) {
                continue;
            }
            long occurrences = objectives.stream()
                    .filter(o -> o.getTarget() == target)
                    .count();
            check(errors, occurrences != 1, quest.getName(), "Objective \"" + objective.getTitle() + "\" has no unique target");
        }
        return errors;
    }
}