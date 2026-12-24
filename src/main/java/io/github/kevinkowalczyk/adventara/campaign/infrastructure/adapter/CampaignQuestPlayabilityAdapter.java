package io.github.kevinkowalczyk.adventara.campaign.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CampaignQuestPlayability;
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
    public Set<QuestId> playableQuestIds(UUID player) {
        return Set.copyOf(questScope.getAllActiveQuestIds(player));
    }
}
