package de.htwsaar.stl.questplugin.campaign.domain;

import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface CampaignRepository {

    List<Campaign> findAll();

    Optional<Campaign> findById(String campaignId);

    List<String> getQuestNames(String campaignId);

    Optional<String> findCampaignIdForQuest(String questName);

    Set<String> getStandaloneQuestNames();
}
