package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


@Component
@RequiredArgsConstructor
public class QuestValidatorImpl implements QuestValidator {

    private final List<QuestValidationRule> rules;

    @Override
    public List<ValidationResult> validateAll(
            final List<QuestConfig> quests,
            final List<NpcDefinition> npcs,
            final Set<String> rewardItemIds) {

        final List<QuestConfig> immutableQuests = List.copyOf(quests);

        final Set<String> questIds = immutableQuests.stream()
                .map(QuestConfig::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());

        final Set<String> npcIds = npcs.stream()
                .map(npc -> npc.id().value())
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());

        final Set<ValidationResult> errors = new LinkedHashSet<>();

        for (QuestConfig quest : immutableQuests) {
            final QuestValidationContext context = new QuestValidationContext(
                    quest,
                    immutableQuests,
                    questIds,
                    npcIds,
                    Set.copyOf(rewardItemIds)
            );

            for (QuestValidationRule rule : rules) {
                rule.validate(context).forEach(error -> errors.add(error.inFile(quest.sourceFile())));
            }
        }

        return List.copyOf(errors);
    }
}
