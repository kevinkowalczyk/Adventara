package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import lombok.Getter;
import lombok.Setter;

/** Defines the quest that completes a campaign. */
@Getter @Setter
public class Completion {

    private QuestId finalQuest;

}
