package de.htwsaar.stl.adventara.quest.infrastructure.adapter;

import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.quest.application.port.CampaignQuestPlayability;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Reads the playable quest scope from the campaign feature. */
@Component
@RequiredArgsConstructor
public class CampaignQuestPlayabilityAdapter implements CampaignQuestPlayability {

    private final CampaignService campaignService;

    @Override
    public Set<String> playableQuestKeys(UUID player) {
        return campaignService.getPlayableQuestNames(player);
    }
}
