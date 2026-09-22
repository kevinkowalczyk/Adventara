package de.htwsaar.stl.questplugin.quest.definition.validator;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;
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
            final List<QuestConfig> quests,
            final List<NpcDefinition> npcs) {

        final List<QuestConfig> immutableQuests = List.copyOf(quests);

        final Set<String> questKeys = immutableQuests.stream()
                .map(QuestConfig::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());

        final Set<String> npcIds = npcs.stream()
                .map(NpcDefinition::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());

        final Set<ValidationResult> errors = new LinkedHashSet<>();

        for (QuestConfig quest : immutableQuests) {
            final QuestValidationContext context = new QuestValidationContext(
                    quest,
                    immutableQuests,
                    questKeys,
                    npcIds
            );

            for (QuestValidationRule rule : rules) {
                errors.addAll(rule.validate(context));
            }
        }

        return List.copyOf(errors);
    }
}
