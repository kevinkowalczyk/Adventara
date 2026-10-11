package de.htwsaar.stl.adventara.campaign.infrastructure.service;

import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;

import java.util.*;

/**
 * Coordinates access to campaign definitions and a player's cached campaign
 * statuses. It does not itself decide which lifecycle transition is valid.
 */
public interface CampaignService {

    /**
     * Returns quests that currently belong to the player's playable scope:
     * standalone quests and quests from campaigns that are in progress.
     */
    Set<String> getPlayableQuestNames(UUID player);
}
