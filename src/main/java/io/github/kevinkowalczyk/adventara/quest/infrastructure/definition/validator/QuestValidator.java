package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;

import java.util.List;
import java.util.Set;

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
     * @param rewardItemIds normalized ids of the items in {@code rewards.yml}
     * @return List of Errors.
     */
    List<ValidationResult> validateAll(
            final List<QuestConfig> quests, final List<NpcDefinition> npcs, final Set<String> rewardItemIds);

}
