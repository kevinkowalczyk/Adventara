package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionDependencies;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/** Runs all quest rules and checks that no quest requires itself through others, before any quest is mapped. */
@Component
@RequiredArgsConstructor
public class QuestValidator {

    /** Every rule bean in the context, injected by Spring. */
    private final List<QuestValidationRule> rules;

    /**
     * @param quests the complete raw catalogue
     * @param rewardItemIds normalized ids of the items in {@code rewards.yml}
     * @return the problems of all quests
     */
    public ConfigProblems validateAll(List<QuestConfig> quests, List<NpcDefinition> npcs, Set<String> rewardItemIds) {
        Set<String> questIds = quests.stream()
                .map(QuestConfig::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
        Set<String> npcIds = npcs.stream()
                .map(npc -> npc.id().value())
                .collect(Collectors.toUnmodifiableSet());
        ConfigProblems problems = new ConfigProblems();

        for (QuestConfig quest : quests) {
            ConfigProblems own = of(quest, problems);
            var context = new QuestValidationContext(quest, quests, questIds, npcIds, rewardItemIds);
            rules.forEach(rule -> rule.validate(context, own));
        }
        validateRequirementsCanBeMet(quests, problems);
        return problems;
    }

    private static void validateRequirementsCanBeMet(List<QuestConfig> quests, ConfigProblems problems) {
        Map<String, QuestConfig> questsById = new LinkedHashMap<>();
        quests.stream()
                .filter(quest -> StringUtils.isNotBlank(quest.getId()))
                .forEach(quest -> questsById.putIfAbsent(quest.getId(), quest));
        Map<String, List<String>> required = new LinkedHashMap<>();
        questsById.forEach((id, quest) -> required.put(id, requiredQuests(quest)));
        for (String id : DefinitionDependencies.neverMet(required)) {
            of(questsById.get(id), problems).add("requirements",
                    "can never be met because the required quests form a cycle");
        }
    }

    private static List<String> requiredQuests(QuestConfig quest) {
        if (quest.getRequirements() == null) {
            return List.of();
        }
        return quest.getRequirements().stream()
                .filter(Objects::nonNull)
                .filter(requirement -> requirement.getType() == RequirementType.QUEST)
                .map(RequirementConfig::getQuest)
                .toList();
    }

    private static ConfigProblems of(QuestConfig quest, ConfigProblems problems) {
        return problems.in(quest.sourceFile(), quest.getId());
    }
}
