package de.htwsaar.stl.questplugin.quest.definition.validator;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;

import java.util.List;

/**
 * Coordinates all registered quest validation rules and aggregates their
 * validation errors.
 *
 * <p>Shared validation data is prepared once and provided to each rule
 *  * through a {@link QuestValidationContext}.</p>
 */
public interface QuestValidator {

    /** Validates given list of Quests.
     *
     * @param quests List of all loaded Quests.
     * @return List of Errors.
     */
    List<ValidationResult> validateAll(final List<QuestConfig> quests, final List<NpcDefinition> npcs);

}
