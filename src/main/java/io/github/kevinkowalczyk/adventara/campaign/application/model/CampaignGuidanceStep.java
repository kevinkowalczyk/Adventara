package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** One concrete action derived from the tracked campaign's current quest state. */
public record CampaignGuidanceStep(
        QuestId questId,
        String questName,
        CampaignGuidanceAction action,
        Optional<CampaignGuidanceContact> contact,
        List<CampaignGuidanceObjective> objectives
) {

    /**
     * Creates a guidance step with immutable contact and objective values.
     *
     * @param questId stable quest identifier
     * @param questName configured quest name
     * @param action action currently available to the player; an NPC unlock also accepts the
     *               quest in the same click
     * @param contact NPC contact for NPC or dialogue actions, or empty for journal actions
     * @param objectives copied objective progress for an active quest, otherwise an empty list
     */
    public CampaignGuidanceStep {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(questName, "questName");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(contact, "contact");
        Objects.requireNonNull(objectives, "objectives");
        objectives = List.copyOf(objectives);
    }
}
