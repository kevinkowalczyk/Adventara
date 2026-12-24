package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/**
 * Orders quest cards: ready before active before the rest; within a status the tracked campaign
 * first, then campaigns in configured order and their quests in story order, side quests last,
 * then by name.
 */
public final class QuestCardOrdering {

    /** A quest view together with the campaign it belongs to. */
    public record Entry(QuestView view, Optional<CampaignSummary> campaign) {
        public Entry {
            Objects.requireNonNull(view, "view");
            Objects.requireNonNull(campaign, "campaign");
        }
    }

    private QuestCardOrdering() {
    }

    public static Comparator<Entry> comparator(Optional<CampaignId> trackedCampaignId) {
        return Comparator.<Entry>comparingInt(entry -> statusRank(entry.view().status()))
                .thenComparingInt(entry -> entry.campaign()
                        .filter(campaign -> trackedCampaignId.filter(campaign.campaignId()::equals).isPresent())
                        .isPresent() ? 0 : 1)
                .thenComparingInt(entry -> entry.campaign().map(CampaignSummary::order).orElse(Integer.MAX_VALUE))
                .thenComparingInt(entry -> entry.campaign()
                        .map(campaign -> campaign.positionOf(entry.view().quest().id()))
                        .orElse(0))
                .thenComparing(entry -> entry.view().quest().name(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(entry -> entry.view().quest().id());
    }

    private static int statusRank(QuestStatus status) {
        return switch (status) {
            case READY -> 0;
            case ACTIVE -> 1;
            case UNLOCKED -> 2;
            case LOCKED -> 3;
            case COMPLETED -> 4;
        };
    }
}
