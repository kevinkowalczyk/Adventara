package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator;

import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;

import java.util.List;
import java.util.Set;

/**
 * Provides the raw quest configuration and shared data required by validation rules.
 *
 * @param quest      the quest currently being validated
 * @param allQuests  all quests available for cross-quest validation
 * @param questKeys  the stable keys of all known quests
 * @param npcIds     the IDs of all known NPCs
 */
public record QuestValidationContext(
        QuestConfig quest,
        List<QuestConfig> allQuests,
        Set<String> questKeys,
        Set<String> npcIds
) {

    public String questKey() {
        return quest.getId();
    }
}
