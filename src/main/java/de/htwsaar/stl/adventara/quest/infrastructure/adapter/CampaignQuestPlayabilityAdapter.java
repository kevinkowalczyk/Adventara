package de.htwsaar.stl.adventara.quest.infrastructure.adapter;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import de.htwsaar.stl.adventara.quest.application.port.CampaignQuestPlayability;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Reads the playable quest scope from the campaign feature. */
@Component
@RequiredArgsConstructor
public class CampaignQuestPlayabilityAdapter implements CampaignQuestPlayability {

    private final PlayerQuestScopeQuery questScope;

    @Override
    public Set<String> playableQuestKeys(UUID player) {
        return questScope.getAllActiveQuestNames(player);
    }
}
