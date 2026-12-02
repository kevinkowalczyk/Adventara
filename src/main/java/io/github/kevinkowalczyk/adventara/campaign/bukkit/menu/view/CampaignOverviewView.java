package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view;

import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignCardModel;
import java.util.List;
import java.util.Objects;

/** Immutable campaign card snapshot consumed by the storybook renderer. */
public record CampaignOverviewView(List<CampaignCardModel> cards) {

    public CampaignOverviewView {
        Objects.requireNonNull(cards, "cards");
        cards = List.copyOf(cards);
    }
}
