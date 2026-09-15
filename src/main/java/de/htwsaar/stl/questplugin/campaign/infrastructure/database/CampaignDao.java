package de.htwsaar.stl.questplugin.campaign.infrastructure.database;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CampaignDao {

    void savePlayer(UUID player, Map<String, CampaignStatus> statuses);

    Set<String> getMissingCampaignIds(UUID player, Set<String> campaignIds);

    void insertCampaignStatuses(UUID player, Collection<String> campaignIds);

    Optional<CampaignStatus> getCampaignStatus(UUID player, String campaignId);

    void setCampaignStatus(UUID player, String campaignId, CampaignStatus status);

    Map<String, CampaignStatus> getCampaignStatuses(UUID player);

    Set<String> getCampaignsWithStatus(UUID player, CampaignStatus status);

    void clearAllCampaignStatuses();
}
