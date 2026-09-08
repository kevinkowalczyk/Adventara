package de.htwsaar.stl.questplugin.quest.definition.validator;

import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.util.List;
import java.util.Set;

/**
 * Provides the quest and shared data required by quest validation rules.
 *
 * @param quest      the quest currently being validated
 * @param allQuests  all quests available for cross-quest validation
 * @param questNames the names of all known quests
 * @param npcIds     the IDs of all known NPCs
 */
public record QuestValidationContext(
        Quest quest,
        List<Quest> allQuests,
        Set<String> questNames,
        Set<String> npcIds
) {

    public String questName() {
        return quest.getName();
    }
}