package de.htwsaar.stl.questplugin.quest.definition.validator;

import com.google.common.collect.ImmutableSet;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Primary
@Component
@RequiredArgsConstructor
public class QuestValidatorImpl implements QuestValidator {

    private final List<QuestValidationRule> rules;

    @Override
    public List<QuestValidationError> validateAll(final List<Quest> quests) {
        List<Quest> immutableQuests = List.copyOf(quests);
        List<QuestValidationError> errors = new ArrayList<>();

        for (Quest quest : immutableQuests) {
            for (QuestValidationRule rule : rules) {
                errors.addAll(rule.validate(quest, immutableQuests));
            }
        }
        errors = ImmutableSet.copyOf(errors).asList();

        return errors;
    }
}