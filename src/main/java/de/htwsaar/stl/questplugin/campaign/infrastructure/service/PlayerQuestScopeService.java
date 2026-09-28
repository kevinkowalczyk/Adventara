package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import java.util.Set;
import java.util.UUID;

/** Resolves the quest definitions visible in a player's campaign scopes. */
public interface PlayerQuestScopeService {

    /** Returns standalone quests plus quests from the tracked campaign. */
    Set<String> getCurrentQuestNames(UUID playerId);

    /** Returns only quests from the tracked campaign, or an empty set when none is tracked. */
    Set<String> getTrackedCampaignQuestNames(UUID playerId);

    /** Returns standalone quests plus quests from every in-progress campaign. */
    Set<String> getAllActiveQuestNames(UUID playerId);

    /** Returns every quest that is not assigned to a campaign. */
    Set<String> getStandaloneQuestNames();

    /** Returns dialogue quests the player has started, readied, or completed. */
    Set<String> getDialogueQuestNames(UUID playerId);
}
