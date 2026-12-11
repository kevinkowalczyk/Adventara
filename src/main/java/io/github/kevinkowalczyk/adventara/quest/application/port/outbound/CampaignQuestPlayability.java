package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Set;
import java.util.UUID;

/** Tells the quest lifecycle which quests the player's campaign progress currently allows. */
public interface CampaignQuestPlayability {

    /**
     * Reads cached campaign state; synchronous and safe from any thread.
     *
     * @return keys of standalone quests and quests of campaigns in progress
     */
    Set<QuestId> playableQuestIds(UUID player);
}
