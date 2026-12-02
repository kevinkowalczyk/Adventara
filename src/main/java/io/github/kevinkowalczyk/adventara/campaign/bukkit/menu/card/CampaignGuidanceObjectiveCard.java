package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceObjective;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import java.util.Objects;
import java.util.Optional;

/** Bukkit-free display snapshot for one objective and its current progress. */
public record CampaignGuidanceObjectiveCard(
        String title,
        int current,
        int required,
        Optional<GuidanceLocation> area
) {

    public CampaignGuidanceObjectiveCard {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(area, "area");
        if (current < 0 || required < 0) {
            throw new IllegalArgumentException("objective progress must be non-negative");
        }
    }

    public static CampaignGuidanceObjectiveCard from(CampaignGuidanceObjective objective) {
        Objects.requireNonNull(objective, "objective");
        return new CampaignGuidanceObjectiveCard(
                objective.title(), objective.current(), objective.required(), objective.area());
    }
}
