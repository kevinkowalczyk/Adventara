package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;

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
