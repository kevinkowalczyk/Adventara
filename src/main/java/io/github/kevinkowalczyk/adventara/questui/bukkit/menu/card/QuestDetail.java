package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.SidebarPresence;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.StatusStyle;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Everything the quest detail view shows, without platform types. Item icons are given as
 * namespaced keys with a fallback, so the renderer can resolve them to materials.
 *
 * @param questId stable quest identifier
 * @param name configured quest name
 * @param style status color and symbol
 * @param statusLabel e.g. "Ready to claim"
 * @param story wrapped description
 * @param campaign the campaign the quest belongs to, if any
 * @param objectives one entry per objective
 * @param rewards one entry per reward
 * @param requirements one entry per requirement
 * @param primaryAction the main toolbar action, if any
 * @param sidebar whether the quest is on the sidebar, pinned or through the tracked story
 */
public record QuestDetail(
        QuestId questId,
        String name,
        StatusStyle style,
        String statusLabel,
        Lore story,
        Optional<CampaignSummary> campaign,
        List<ObjectiveEntry> objectives,
        List<RewardEntry> rewards,
        List<RequirementEntry> requirements,
        Optional<QuestCardAction> primaryAction,
        SidebarPresence sidebar
) {

    public QuestDetail {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(statusLabel, "statusLabel");
        Objects.requireNonNull(story, "story");
        Objects.requireNonNull(campaign, "campaign");
        Objects.requireNonNull(primaryAction, "primaryAction");
        Objects.requireNonNull(sidebar, "sidebar");
        objectives = List.copyOf(objectives);
        rewards = List.copyOf(rewards);
        requirements = List.copyOf(requirements);
    }

    /** One objective with its icon, explanatory lines and progress. */
    public record ObjectiveEntry(
            String iconKey,
            String fallbackIconKey,
            String title,
            List<String> details,
            int current,
            int required
    ) {
        public ObjectiveEntry {
            Objects.requireNonNull(iconKey, "iconKey");
            Objects.requireNonNull(fallbackIconKey, "fallbackIconKey");
            Objects.requireNonNull(title, "title");
            details = List.copyOf(details);
        }

        public boolean done() {
            return current >= required;
        }
    }

    /**
     * One reward shown as a real item.
     *
     * @param amount stack size to show (clamped to the item's maximum by the renderer)
     * @param label e.g. "8 Iron Ingot", "24 Coins", "90 Combat XP"
     * @param glint whether the item glints, e.g. a legendary weapon
     */
    public record RewardEntry(String iconKey, int amount, String label, boolean glint) {
        public RewardEntry {
            Objects.requireNonNull(iconKey, "iconKey");
            Objects.requireNonNull(label, "label");
        }
    }

    /** One requirement and whether the player meets it. */
    public record RequirementEntry(String label, boolean met) {
        public RequirementEntry {
            Objects.requireNonNull(label, "label");
        }
    }
}
