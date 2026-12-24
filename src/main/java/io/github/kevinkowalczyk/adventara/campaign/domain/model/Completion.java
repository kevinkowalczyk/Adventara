package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;

import java.util.Objects;

/** Defines the quest that completes a campaign. */
public record Completion(QuestId finalQuest) {

    public Completion {
        Objects.requireNonNull(finalQuest, "finalQuest");
    }
}
