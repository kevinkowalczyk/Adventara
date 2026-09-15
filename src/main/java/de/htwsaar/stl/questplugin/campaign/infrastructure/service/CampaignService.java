package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CampaignService {

    List<Campaign> getCampaignsWithStatus(UUID player, CampaignStatus status);

    Optional<CampaignStatus> getCampaignStatus(UUID player, String campaignId);

    void updateStatus(UUID player, String campaignId, CampaignStatus campaignStatus);

    void addMissingCampaigns(UUID player, Collection<Campaign> campaigns);

    Collection<Campaign> findMissingCampaigns(UUID player);
}