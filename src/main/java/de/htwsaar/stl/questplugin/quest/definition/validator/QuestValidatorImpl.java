package de.htwsaar.stl.questplugin.quest.definition.validator;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;


@Component
@RequiredArgsConstructor
public class QuestValidatorImpl implements QuestValidator {

    private final List<QuestValidationRule> rules;

    @Override
    public List<ValidationResult> validateAll(
            final List<Quest> quests,
            final List<NpcDefinition> npcs) {

        final List<Quest> immutableQuests = List.copyOf(quests);

        final Set<String> questNames = immutableQuests.stream()
                .map(Quest::getName)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());

        final Set<String> npcIds = npcs.stream()
                .map(NpcDefinition::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());

        final Set<ValidationResult> errors = new LinkedHashSet<>();

        for (Quest quest : immutableQuests) {
            final QuestValidationContext context = new QuestValidationContext(
                    quest,
                    immutableQuests,
                    questNames,
                    npcIds
            );

            for (QuestValidationRule rule : rules) {
                errors.addAll(rule.validate(context));
            }
        }

        return List.copyOf(errors);
    }
}