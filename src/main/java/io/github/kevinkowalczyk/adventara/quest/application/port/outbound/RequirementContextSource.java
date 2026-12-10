package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Completes a requirement context with player state owned by other features (currently skill
 * levels), so the quest application does not depend on those features directly.
 */
public interface RequirementContextSource {

    /**
     * Captures the player's current state; synchronous, read-only and safe from any thread.
     *
     * @param completedQuests keys of quests the player has completed
     * @param npcId NPC the player is interacting with, or empty outside NPC interactions
     * @return immutable context for one requirement evaluation
     */
    RequirementContext contextFor(UUID player, Set<QuestId> completedQuests, Optional<NpcId> npcId);
}
