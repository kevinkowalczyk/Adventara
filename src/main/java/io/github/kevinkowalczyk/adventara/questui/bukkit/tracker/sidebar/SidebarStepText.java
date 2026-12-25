package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import java.util.Optional;

/**
 * Turns the highlighted guidance step into a short sidebar line. Steps the quest list below
 * already shows (continuing an active quest) produce no line.
 */
public final class SidebarStepText {

    static final String CLAIM = "Claim: ";
    static final String NEW_QUEST = "New quest: ";
    static final String TALK_TO = "Talk to ";

    private SidebarStepText() {
    }

    public static Optional<String> of(CampaignGuidanceStep step) {
        return switch (step.action()) {
            case TRACK_OBJECTIVES -> Optional.empty();
            case CLAIM_REWARD -> Optional.of(CLAIM + quest(step, CLAIM));
            case ACCEPT_FROM_JOURNAL -> Optional.of(NEW_QUEST + quest(step, NEW_QUEST));
            case UNLOCK_AT_NPC, ACCEPT_AT_NPC, ACCEPT_IN_DIALOGUE -> step.contact()
                    .map(contact -> TALK_TO + QuestSidebarLayout.fit(contact.displayName(),
                            QuestSidebarLayout.NAME_WIDTH - TALK_TO.length()))
                    .or(() -> Optional.of(NEW_QUEST + quest(step, NEW_QUEST)));
        };
    }

    private static String quest(CampaignGuidanceStep step, String prefix) {
        return QuestSidebarLayout.fit(step.questName(), QuestSidebarLayout.NAME_WIDTH - prefix.length());
    }
}
