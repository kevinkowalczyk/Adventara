package io.github.kevinkowalczyk.adventara.content;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** D3 planning values: collect4, combat6, delivery3, exploration15, encounter5–6 minutes. */
final class StoryTimeEstimate {
    private final BundledContent content;
    private final Map<String, String> encounterByQuest = new HashMap<>();

    StoryTimeEstimate(BundledContent content) {
        this.content = content;
        content.dialogueConfigs.forEach(dialogue -> dialogue.getNodes().values().forEach(node ->
                node.getChoices().stream().filter(choice -> "START_ENCOUNTER".equals(choice.getAction()))
                        .filter(choice -> choice.getCondition() != null && choice.getCondition().getQuests() != null)
                        .forEach(choice -> choice.getCondition().getQuests().stream()
                                .filter(quest -> "ACTIVE".equals(quest.getStatus()))
                                .forEach(quest -> encounterByQuest.put(quest.getId(), choice.getEncounter())))));
    }

    int minutes(Set<QuestId> questIds) {
        int total = 0;
        for (var quest : content.questConfigs) {
            if (!questIds.contains(QuestId.of(quest.getId()))) { continue; }
            String encounterId = encounterByQuest.get(quest.getId());
            if (encounterId != null) {
                var encounter = content.encounters.stream().filter(value -> encounterId.equals(value.getId()))
                        .findFirst().orElseThrow();
                total += Math.min(6, encounter.getTimeoutSeconds() / 60);
            } else {
                total += quest.getObjectives().values().stream().mapToInt(StoryTimeEstimate::minutes).sum();
            }
        }
        return total;
    }

    private static int minutes(ObjectiveConfig objective) {
        return switch (objective.getType()) {
            case BLOCK_BREAK, CRAFT_ITEM -> 4;
            case ENTITY_KILL -> 6;
            case COMPLETE_ENCOUNTER -> 6;
            case DELIVERY -> 3;
            case DISCOVER_STRUCTURE -> 15;
            case VISIT_LOCATION -> 5;
            case TALK_TO_NPC -> 2;
        };
    }
}
