package de.htwsaar.stl.questplugin.campaign;

import de.htwsaar.stl.questplugin.campaign.model.Campaign;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface CampaignRepository {

    Optional<Campaign> findById(String campaignId);

    List<String> getQuestNames(String campaignId);

    Optional<String> findCampaignIdForQuest(String questName);

    Set<String> getStandaloneQuestNames();
}