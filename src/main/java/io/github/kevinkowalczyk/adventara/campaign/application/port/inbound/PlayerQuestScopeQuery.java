package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Collection;
import java.util.UUID;

/** Reads cached quest scopes exposed to a player-facing campaign or quest use case. */
public interface PlayerQuestScopeQuery {

    /**
     * Returns standalone quests plus quests from the player's tracked campaign.
     *
     * <p>This synchronous cache query may run on any thread and does not mutate campaign or quest
     * state.</p>
     *
     * @param playerId the player whose visible quest scope is read
     * @return the stable quest identifiers visible in the current scope
     */
    Collection<QuestId> getCurrentQuestIds(UUID playerId);

    /**
     * Returns only quests from the player's tracked campaign, or an empty collection when none is tracked.
     *
     * <p>This synchronous cache query may run on any thread and does not mutate campaign or quest
     * state.</p>
     *
     * @param playerId the player whose tracked campaign is read
     * @return quest identifiers from the tracked campaign
     */
    Collection<QuestId> getTrackedCampaignQuestIds(UUID playerId);

    /**
     * Returns standalone quests plus quests from every in-progress campaign.
     *
     * <p>This synchronous cache query may run on any thread and does not mutate campaign or quest
     * state.</p>
     *
     * @param playerId the player whose active campaign scopes are read
     * @return quest identifiers from standalone and in-progress campaign scopes
     */
    Collection<QuestId> getAllActiveQuestIds(UUID playerId);

    /**
     * Returns every quest that is not assigned to a campaign.
     *
     * <p>This synchronous definition query may run on any thread and does not mutate state.</p>
     *
     * @return stable identifiers of standalone quests
     */
    Collection<QuestId> getStandaloneQuestIds();

    /**
     * Returns dialogue quests the player has started, readied, or completed.
     *
     * <p>This synchronous cache query may run on any thread and does not mutate quest state.</p>
     *
     * @param playerId the player whose dialogue quest visibility is read
     * @return stable identifiers of visible dialogue quests
     */
    Collection<QuestId> getDialogueQuestIds(UUID playerId);
}
