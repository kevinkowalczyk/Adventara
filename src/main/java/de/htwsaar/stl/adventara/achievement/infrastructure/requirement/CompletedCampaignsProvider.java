package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedCampaignsProvider implements AchievementRequirementProvider {
    private final CampaignCache campaigns;
    private final CampaignRepository definitions;
    @Override public void validateRequirement(AchievementRequirement requirement) {
        AchievementRequirementProvider.super.validateRequirement(requirement);
        if (!requirement.getTarget().equals("*") && definitions.findById(requirement.getTarget()).isEmpty())
            throw new IllegalArgumentException("unknown campaign target: " + requirement.getTarget());
    }
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.CAMPAIGN_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return getDistinctIdentities(player, requirement).orElseThrow().size();
    }
    @Override public Optional<Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        return Optional.of(campaigns.getAll(player).entrySet().stream()
                .filter(entry -> entry.getValue() == CampaignStatus.COMPLETED)
                .filter(entry -> requirement.getTarget().equals("*") || requirement.getTarget().equals(entry.getKey()))
                .map(Map.Entry::getKey).collect(Collectors.toSet()));
    }
}
