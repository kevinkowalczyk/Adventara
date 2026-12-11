package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct completed campaign IDs from {@link PlayerCampaignStateReader}.
 *
 * <p>The target is {@code AchievementTarget.CampaignId} for one campaign or
 * {@code AchievementTarget.All} for all campaigns. Each ID whose status is
 * {@link CampaignStatus#COMPLETED} contributes one unit. Progress is derived from the
 * existing campaign state, without a separate persisted achievement counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedCampaignsProvider implements AchievementRequirementProvider {
    private final PlayerCampaignStateReader campaigns;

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
        String selectedCampaignId = switch (key.target()) {
            case AchievementTarget.All ignored -> null;
            case AchievementTarget.CampaignId campaign -> campaign.value();
            default -> throw new IllegalArgumentException("Not a campaign measurement: " + key);
        };
        return Optional.of(campaigns.getCampaignIdsWithStatus(playerId, CampaignStatus.COMPLETED)
                        .stream()
                        .map(campaignId -> campaignId.value())
                        .filter(campaignId -> selectedCampaignId == null
                                || selectedCampaignId.equals(campaignId))
                        .collect(Collectors.toSet()));
    }
}
