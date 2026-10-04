package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Distinct completed campaign IDs, or one configured ID; derived from campaign statuses. */
@Component
@RequiredArgsConstructor
public class CompletedCampaignsProvider implements AchievementRequirementProvider {
    private final CampaignCache campaigns;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.CAMPAIGN_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        var statuses = campaigns.getAll(player);
        return requirement.getTarget().equals("*")
                ? (int) statuses.values().stream().filter(status -> status == CampaignStatus.COMPLETED).count()
                : statuses.get(requirement.getTarget()) == CampaignStatus.COMPLETED ? 1 : 0;
    }
}
