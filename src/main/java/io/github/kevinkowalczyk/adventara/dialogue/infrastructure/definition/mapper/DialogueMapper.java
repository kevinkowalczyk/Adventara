package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import lombok.RequiredArgsConstructor;
import java.util.Optional;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.Condition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.EncounterCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.SkillCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConditionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueNodeConfig;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Builds domain dialogues; a choice that accepts a quest also gets the requirements of that quest as conditions. */
@Component
@RequiredArgsConstructor
public class DialogueMapper implements Function<DialogueConfig, Dialogue> {

    private final QuestCatalogQuery questCatalog;

    @Override
    public Dialogue apply(DialogueConfig config) {
        Map<String, DialogueNode> nodes = new LinkedHashMap<>();

        config.getNodes()
                .forEach((key, node) -> nodes.put(key, mapNode(node)));

        return new Dialogue(DialogueId.of(config.getId()), config.getStart(), nodes,
                mapConditions(config.getCondition()), config.getPriority());
    }

    private List<Condition> mapConditions(DialogueConditionConfig config) {
        if (config == null) {
            return List.of();
        }

        List<Condition> conditions = new ArrayList<>();
        if (config.getQuests() != null) {
            config.getQuests().forEach(quest ->
                    conditions.add(new QuestCondition(QuestId.of(quest.getId()), quest.acceptedStatuses().stream()
                            .map(QuestStatus::valueOf).collect(Collectors.toSet()))));
        }
        if (config.getSkills() != null) {
            config.getSkills().forEach(skill ->
                    conditions.add(new SkillCondition(SkillType.valueOf(skill.getType()), skill.getLevel())));
        }
        if (config.getEncounters() != null) {
            config.getEncounters().forEach(encounter -> conditions.add(new EncounterCondition(
                    EncounterId.of(encounter.getId()), EncounterStatus.valueOf(encounter.getStatus()))));
        }
        return List.copyOf(conditions);
    }

    private DialogueNode mapNode(DialogueNodeConfig config) {
        return new DialogueNode(config.getText(),
                config.getChoices().stream().map(this::mapChoice).toList());
    }

    private DialogueChoice mapChoice(DialogueChoiceConfig config) {
        List<Condition> conditions = new ArrayList<>(mapConditions(config.getCondition()));
        if (DialogueAction.ACCEPT_QUEST.name().equals(config.getAction())) {
            conditions.addAll(requirementsOf(QuestId.of(config.getQuest())));
        }
        return new DialogueChoice(
                config.getText(),
                config.getNext(),
                config.getQuest() == null ? null : QuestId.of(config.getQuest()),
                config.getEncounter() == null ? null : EncounterId.of(config.getEncounter()),
                config.getAction() == null
                        ? null
                        : DialogueAction.valueOf(config.getAction()),
                conditions
        );
    }

    /** Without them the player could pick a choice that the quest lifecycle then refuses. */
    private List<Condition> requirementsOf(QuestId questId) {
        return questCatalog.getQuest(questId).stream()
                .flatMap(quest -> quest.requirements().stream())
                .flatMap(requirement -> asCondition(requirement).stream())
                .toList();
    }

    private static Optional<Condition> asCondition(Requirement requirement) {
        return switch (requirement) {
            case CompletedQuestRequirement completed ->
                    Optional.of(new QuestCondition(completed.quest(), QuestStatus.COMPLETED));
            case SkillLevelRequirement skill -> Optional.of(new SkillCondition(skill.skill(), skill.level()));
            // The conversation itself is the talk with an NPC.
            case TalkToNpcRequirement ignored -> Optional.empty();
        };
    }
}
