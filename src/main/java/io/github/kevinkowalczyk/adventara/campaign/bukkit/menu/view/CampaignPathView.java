package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view;

import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignPathNodeCard;
import java.util.List;
import java.util.Objects;

/** Immutable, display-ready path snapshot consumed by the detail renderer. */
public record CampaignPathView(String chapterLabel, List<CampaignPathNodeCard> nodes) {

    public CampaignPathView {
        Objects.requireNonNull(chapterLabel, "chapterLabel");
        Objects.requireNonNull(nodes, "nodes");
        nodes = List.copyOf(nodes);
    }
}
