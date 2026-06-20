package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.Reward;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Primary
@Component
public class QuestValidatorImpl implements QuestValidator {

    private List<Quest> quests;
    private List<QuestError> errors;

    @Override
    public List<QuestError> validateAll(List<Quest> quests) {
        this.quests = quests;
        errors = new ArrayList<>();

        quests.forEach(this::validateQuest);

        return errors;
    }

    private void validateQuest(Quest quest) {
        validateSimpleFields(quest);
        validateObjectives(quest);
        validateRewards(quest);
        validateUniqueName(quest);
        validateRequiredQuests(quest);
    }

    private void validateSimpleFields(Quest quest) {
        if (quest.getName().isEmpty()) {
            errors.add(new QuestError(quest.getName(), "Quest name is empty"));
        }
        if (quest.getDescription().isEmpty()) {
            errors.add(new QuestError(quest.getName(), "Quest description is empty"));
        }
        if (quest.getQuestType() == null) {
            errors.add(new QuestError(quest.getName(), "Quest has no quest type"));
        }
    }

    private void validateObjectives(Quest quest) {
        List<Objective> objectives = quest.getObjectives();
        if (objectives.isEmpty()) {
            errors.add(new QuestError(quest.getName(), "Quest has no objectives"));
        }
        for (Objective objective : objectives) {
            if (objective.getTitle().isEmpty()) {
                errors.add(new QuestError(quest.getName(), "Objective \"\" has no title"));
            }
            if (objective.getTarget() == null) {
                errors.add(new QuestError(quest.getName(), "Objective \"" + objective.getTitle() + "\" has no target"));
            }
            if (objective.getAmount() < 1) {
                errors.add(new QuestError(quest.getName(), "Objective \"" + objective.getTitle() + "\" has amount < 1"));
            }
        }
    }

    private void validateRewards(Quest quest) {
        List<Reward> rewards = quest.getRewards();
        if (rewards.isEmpty()) {
            errors.add(new QuestError(quest.getName(), "Quest has no rewards"));
        }
        for (Reward reward : rewards) {
            if (reward.getName() == null) {
                errors.add(new QuestError(quest.getName(), "Reward \"\" has no name"));
            }
            if (reward.getAmount() < 1) {
                errors.add(new QuestError(quest.getName(), "Reward \"" + reward.getName() + "\" has amount < 1"));
            }
        }
    }

    private void validateUniqueName(Quest  quest) {
        String name = quest.getName();
        long occurrences = quests.stream()
                .filter(q -> q.getName().equals(name))
                .count();
        if (occurrences != 1) {
            errors.add(new QuestError(quest.getName(), "Quest has no unique name"));
        }
    }

    private void validateRequiredQuests(Quest quest) {
        List<String> requiredQuests = quest.getRequiredQuests();
        for (String requiredQuest : requiredQuests) {
            if (requiredQuest == null || requiredQuest.isEmpty()) {
                errors.add(new QuestError(quest.getName(), "The quest has a null or empty required quest"));
            }
            boolean requiredQuestMissing = quests
                    .stream()
                    .noneMatch(q -> q.getName().equals(requiredQuest));
            if (requiredQuestMissing) {
                errors.add(new QuestError(quest.getName(), "Required quest \"" + requiredQuest + "\" does not exist"));
            }
        }
    }
}
