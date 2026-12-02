package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import java.util.List;
import java.util.Objects;

/** Bukkit-free content for an empty or not-yet-ready guidance view. */
public record CampaignGuidanceStateCard(
        String iconKey,
        String title,
        List<String> details,
        boolean chooseStoryAction
) {

    public CampaignGuidanceStateCard(String iconKey, String title, List<String> details) {
        this(iconKey, title, details, false);
    }

    public CampaignGuidanceStateCard {
        Objects.requireNonNull(iconKey, "iconKey");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(details, "details");
        details = List.copyOf(details);
    }

    public static CampaignGuidanceStateCard from(CampaignGuidanceState state) {
        Objects.requireNonNull(state, "state");
        return switch (state) {
            case LOADING -> new CampaignGuidanceStateCard(
                    "minecraft:clock", CampaignMenuTexts.GUIDANCE_LOADING, List.of());
            case FAILED -> new CampaignGuidanceStateCard(
                    "minecraft:barrier", CampaignMenuTexts.GUIDANCE_FAILED, List.of());
            case UNAVAILABLE -> new CampaignGuidanceStateCard(
                    "minecraft:gray_dye", CampaignMenuTexts.GUIDANCE_UNAVAILABLE, List.of());
            case NO_TRACKED_CAMPAIGN -> new CampaignGuidanceStateCard(
                    "minecraft:filled_map", CampaignMenuTexts.CHOOSE_STORY,
                    List.of(CampaignMenuTexts.CHOOSE_STORY_DETAILS), true);
            case AVAILABLE -> new CampaignGuidanceStateCard(
                    "minecraft:compass", CampaignMenuTexts.GUIDANCE_READY, List.of());
            case NO_STEPS -> new CampaignGuidanceStateCard(
                    "minecraft:clock", CampaignMenuTexts.GUIDANCE_WAITING,
                    List.of(CampaignMenuTexts.GUIDANCE_WAITING_DETAILS));
        };
    }
}
