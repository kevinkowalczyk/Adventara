package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPathNode;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Objects;
import java.util.Optional;

/**
 * Bukkit-free visual mapping for one story-path node.
 *
 * @param questId the quest to open on click; empty while the node is hidden as a spoiler
 */
public record CampaignPathNodeCard(
        Optional<QuestId> questId,
        String title,
        String iconKey,
        String symbol,
        boolean glint,
        boolean spoilerHidden
) {

    public CampaignPathNodeCard {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(iconKey, "iconKey");
        Objects.requireNonNull(symbol, "symbol");
    }

    public static CampaignPathNodeCard from(CampaignPathNode node, boolean current) {
        Objects.requireNonNull(node, "node");
        if (node.status() == QuestStatus.LOCKED) {
            return new CampaignPathNodeCard(
                    Optional.empty(), "???", "minecraft:gray_stained_glass_pane", "◇", false, true);
        }
        if (node.status() == QuestStatus.COMPLETED) {
            return new CampaignPathNodeCard(
                    Optional.of(node.questId()), node.questName(), "minecraft:emerald", "✔", false, false);
        }
        if (current) {
            return new CampaignPathNodeCard(
                    Optional.of(node.questId()), node.questName(), "minecraft:compass", "★", true, false);
        }
        return new CampaignPathNodeCard(
                Optional.of(node.questId()), node.questName(), "minecraft:writable_book", "✦", false, false);
    }
}
