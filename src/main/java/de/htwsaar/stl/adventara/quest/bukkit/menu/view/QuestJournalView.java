package de.htwsaar.stl.adventara.quest.bukkit.menu.view;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Prepared journal cards and separate campaign guidance for one selected scope. */
public record QuestJournalView(
        List<QuestView> quests,
        Optional<String> guidanceCampaignId,
        Optional<CampaignGuidancePresentation> campaignGuidance
) {

    public QuestJournalView {
        Objects.requireNonNull(quests, "quests");
        Objects.requireNonNull(guidanceCampaignId, "guidanceCampaignId");
        Objects.requireNonNull(campaignGuidance, "campaignGuidance");
        quests = List.copyOf(quests);
    }
}
