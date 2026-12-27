package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;

import java.util.List;
import java.util.Set;

/**
 * Provides the raw quest configuration and shared data required by validation rules.
 *
 * @param quest      the quest currently being validated
 * @param allQuests  all quests available for cross-quest validation
 * @param questIds  the stable keys of all known quests
 * @param npcIds     the IDs of all known NPCs
 * @param rewardItemIds the normalized ids of all items in {@code rewards.yml}
 * @param areaIds    the ids of all areas in {@code areas.yml}
 */
public record QuestValidationContext(
        QuestConfig quest,
        List<QuestConfig> allQuests,
        Set<String> questIds,
        Set<String> npcIds,
        Set<String> rewardItemIds,
        Set<String> areaIds
) {
}
