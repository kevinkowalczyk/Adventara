package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct completed campaign IDs from {@link CampaignCache}.
 *
 * <p>The target is {@code AchievementTarget.CampaignId} for one campaign or
 * {@code AchievementTarget.All} for all campaigns. Each ID whose status is
 * {@link CampaignStatus#COMPLETED} contributes one unit. Progress is derived from the
 * existing campaign state, without a separate persisted achievement counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedCampaignsProvider implements AchievementRequirementProvider {
    private final CampaignCache campaigns;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.CAMPAIGN_COMPLETED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        return getDistinctIdentities(playerId, key).orElseThrow().size();
    }

    @Override
    public Optional<Set<String>> getDistinctIdentities(
            UUID playerId,
            AchievementProgressKey key
    ) {
        String selectedCampaign = switch (key.target()) {
            case AchievementTarget.All ignored -> null;
            case AchievementTarget.CampaignId campaign -> campaign.value();
            default -> throw new IllegalArgumentException("Not a campaign measurement: " + key);
        };
        return Optional.of(campaigns.getAll(playerId)
                        .entrySet()
                        .stream()
                        .filter(entry -> entry.getValue() == CampaignStatus.COMPLETED)
                        .filter(entry -> selectedCampaign == null
                                || selectedCampaign.equals(entry.getKey()))
                        .map(Map.Entry::getKey)
                        .collect(Collectors.toSet()));
    }
}
