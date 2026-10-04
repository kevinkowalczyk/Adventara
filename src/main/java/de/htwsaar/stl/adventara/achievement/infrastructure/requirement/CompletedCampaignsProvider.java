package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedCampaignsProvider implements AchievementRequirementProvider {
    private final CampaignCache campaigns;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.CAMPAIGN_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return getDistinctIdentities(player, requirement).orElseThrow().size();
    }
    @Override public Optional<Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        return java.util.Optional.of(campaigns.getAll(player).entrySet().stream()
                .filter(entry -> entry.getValue() == CampaignStatus.COMPLETED)
                .filter(entry -> requirement.getTarget().equals("*") || requirement.getTarget().equals(entry.getKey()))
                .map(java.util.Map.Entry::getKey).collect(java.util.stream.Collectors.toSet()));
    }
}
